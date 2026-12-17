import { Pool } from 'pg';
import { ExamSubmissionRecord } from '../types.js';

export class PostgresStore {
  private readonly pool: Pool | null = null;
  private healthy = false;

  constructor(databaseUrl: string | null) {
    if (databaseUrl) {
      this.pool = new Pool({
        connectionString: databaseUrl,
        max: 20, // Per worker process; with 8 workers = 160 max connections (use PgBouncer in prod)
        idleTimeoutMillis: 30_000,
        connectionTimeoutMillis: 3_000,
      });

      this.pool.on('error', () => {
        this.healthy = false;
      });
    }
  }

  async init(): Promise<void> {
    if (!this.pool) return;
    try {
      await this.pool.query('SELECT 1');
      this.healthy = true;
    } catch {
      this.healthy = false;
    }
  }

  isConnected(): boolean {
    return this.pool !== null && this.healthy;
  }

  /**
   * Bulk-inserts a batch of submissions in a single round trip using UNNEST
   * and ON CONFLICT DO NOTHING for idempotency.
   */
  async insertSubmissionsBatch(records: ExamSubmissionRecord[]): Promise<void> {
    if (!this.pool || !this.healthy || records.length === 0) return;

    const submissionIds = records.map((r) => r.submissionId);
    const idempotencyKeys = records.map((r) => r.idempotencyKey);
    const examIds = records.map((r) => r.examId);
    const userIds = records.map((r) => r.userId);
    const totalQuestions = records.map((r) => r.totalQuestions);
    const correctCounts = records.map((r) => r.correctCount);
    const wrongCounts = records.map((r) => r.wrongCount);
    const unattemptedCounts = records.map((r) => r.unattemptedCount);
    const finalScores = records.map((r) => r.finalScore);
    const maxScores = records.map((r) => r.maxScore);
    const accuracyPercents = records.map((r) => r.accuracyPercent);
    const durationSeconds = records.map((r) => r.durationSeconds);
    const submittedAts = records.map((r) => r.submittedAt);

    await this.pool.query(
      `INSERT INTO exam_submissions (
        submission_id, idempotency_key, exam_id, user_id,
        total_questions, correct_count, wrong_count, unattempted_count,
        final_score, max_score, accuracy_percent, duration_seconds, submitted_at
      )
      SELECT * FROM UNNEST(
        $1::uuid[], $2::varchar[], $3::varchar[], $4::varchar[],
        $5::int[], $6::int[], $7::int[], $8::int[],
        $9::double precision[], $10::double precision[], $11::double precision[],
        $12::int[], $13::timestamptz[]
      )
      ON CONFLICT (idempotency_key, submitted_at) DO NOTHING`,
      [
        submissionIds,
        idempotencyKeys,
        examIds,
        userIds,
        totalQuestions,
        correctCounts,
        wrongCounts,
        unattemptedCounts,
        finalScores,
        maxScores,
        accuracyPercents,
        durationSeconds,
        submittedAts,
      ]
    );
  }

  async close(): Promise<void> {
    if (this.pool) {
      await this.pool.end();
    }
  }
}
