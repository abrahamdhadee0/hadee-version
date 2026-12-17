import crypto from 'node:crypto';
import { CacheClient } from '../cache/multiTierCache.js';
import { PostgresStore } from '../db/postgres.js';
import { ExamStats, ExamSubmissionRecord, ExamSubmissionRequest, Question } from '../types.js';

/**
 * High-throughput async write-behind submission service.
 * Grades immediately in-memory (<1ms), caches idempotency responses, updates
 * live stats, and batches DB persistence so 50k simultaneous exam ends don't
 * exhaust PostgreSQL connection pools.
 */
export class SubmissionService {
  private buffer: ExamSubmissionRecord[] = [];
  private flushTimer: NodeJS.Timeout | null = null;
  private readonly statsByExam = new Map<string, { count: number; accuracySum: number }>();
  private totalProcessed = 0;

  constructor(
    private readonly cache: CacheClient,
    private readonly db: PostgresStore,
    private readonly batchSize: number,
    private readonly flushIntervalMs: number
  ) {
    this.flushTimer = setInterval(() => {
      void this.flush();
    }, this.flushIntervalMs);
    this.flushTimer.unref();
  }

  async submitExam(
    examId: string,
    questions: Question[],
    req: ExamSubmissionRequest,
    idempotencyKey?: string
  ): Promise<{ record: ExamSubmissionRecord; deduplicated: boolean }> {
    const key = idempotencyKey || crypto.randomUUID();
    const cacheKey = `idem:sub:${key}`;

    if (idempotencyKey) {
      const existing = await this.cache.get(cacheKey);
      if (existing) {
        return { record: JSON.parse(existing) as ExamSubmissionRecord, deduplicated: true };
      }
    }

    const marksPerCorrect = typeof req.marksPerCorrect === 'number' ? req.marksPerCorrect : 1.0;
    const negativeMarks = typeof req.negativeMarks === 'number' ? req.negativeMarks : 0.0;
    const answers = req.selectedAnswers || {};

    let correctCount = 0;
    let wrongCount = 0;
    let unattemptedCount = 0;

    for (let i = 0; i < questions.length; i++) {
      const chosen = answers[String(i)] ?? answers[String(questions[i].id)];
      if (chosen === undefined || chosen === null) {
        unattemptedCount++;
      } else if (chosen === questions[i].correctOptionIndex) {
        correctCount++;
      } else {
        wrongCount++;
      }
    }

    const rawScore = correctCount * marksPerCorrect - wrongCount * negativeMarks;
    const finalScore = Math.max(0, Math.round(rawScore * 100) / 100);
    const maxScore = Math.round(questions.length * marksPerCorrect * 100) / 100;
    const accuracyPercent =
      questions.length > 0 ? Math.round((correctCount / questions.length) * 10000) / 100 : 0;

    const record: ExamSubmissionRecord = {
      submissionId: crypto.randomUUID(),
      idempotencyKey: key,
      examId,
      userId: req.userId || 'anonymous',
      totalQuestions: questions.length,
      correctCount,
      wrongCount,
      unattemptedCount,
      finalScore,
      maxScore,
      accuracyPercent,
      durationSeconds: req.durationSeconds ?? 0,
      submittedAt: new Date().toISOString(),
    };

    // Cache idempotency result for 10 minutes
    await this.cache.set(cacheKey, JSON.stringify(record), 600_000);

    // Update live in-memory stats
    const stat = this.statsByExam.get(examId) || { count: 0, accuracySum: 0 };
    stat.count += 1;
    stat.accuracySum += accuracyPercent;
    this.statsByExam.set(examId, stat);
    this.totalProcessed += 1;

    // Enqueue for batched DB write
    this.buffer.push(record);
    if (this.buffer.length >= this.batchSize) {
      void this.flush();
    }

    return { record, deduplicated: false };
  }

  getExamStats(examId: string): ExamStats {
    const stat = this.statsByExam.get(examId);
    if (!stat || stat.count === 0) {
      return { examId, totalSubmissions: 0, averageAccuracy: 0 };
    }
    return {
      examId,
      totalSubmissions: stat.count,
      averageAccuracy: Math.round((stat.accuracySum / stat.count) * 100) / 100,
    };
  }

  getTotalProcessed(): number {
    return this.totalProcessed;
  }

  getPendingQueueSize(): number {
    return this.buffer.length;
  }

  async flush(): Promise<void> {
    if (this.buffer.length === 0) return;
    const batch = this.buffer.splice(0, this.batchSize);
    try {
      await this.db.insertSubmissionsBatch(batch);
    } catch {
      // On transient DB error, re-queue up to a bounded cap so memory stays safe
      if (this.buffer.length < this.batchSize * 10) {
        this.buffer.unshift(...batch);
      }
    }
  }

  async shutdown(): Promise<void> {
    if (this.flushTimer) {
      clearInterval(this.flushTimer);
      this.flushTimer = null;
    }
    while (this.buffer.length > 0) {
      const prevLen = this.buffer.length;
      await this.flush();
      if (this.buffer.length === prevLen) break;
    }
  }
}
