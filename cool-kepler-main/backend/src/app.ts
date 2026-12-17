import Fastify, { FastifyInstance } from 'fastify';
import compress from '@fastify/compress';
import cors from '@fastify/cors';
import etag from '@fastify/etag';
import helmet from '@fastify/helmet';
import { AppConfig } from './config.js';
import { QuestionBank } from './data/questionBank.js';
import { MultiTierCache } from './cache/multiTierCache.js';
import { PostgresStore } from './db/postgres.js';
import { SubmissionService } from './services/submissionQueue.js';
import { AuthService } from './services/authService.js';
import { AiService } from './services/aiService.js';
import { createRateLimitHook, LoadGuard } from './middleware/rateLimiter.js';
import { ExamSubmissionRequest } from './types.js';

export interface AppContext {
  app: FastifyInstance;
  questionBank: QuestionBank;
  cache: MultiTierCache;
  db: PostgresStore;
  submissions: SubmissionService;
  loadGuard: LoadGuard;
}

export async function buildApp(config: AppConfig): Promise<AppContext> {
  const app = Fastify({
    logger: { level: config.logLevel },
    trustProxy: true,
    connectionTimeout: 10_000,
    keepAliveTimeout: 65_000, // Slightly higher than ALB/Nginx 60s keepalive
    requestTimeout: 15_000,
    bodyLimit: 512 * 1024, // 512 KB max request body
  });

  const questionBank = new QuestionBank(config.assetsDir);
  const cache = new MultiTierCache({
    redisUrl: config.redisUrl,
    maxItems: config.l1CacheMaxItems,
    defaultTtlMs: config.l1CacheTtlMs,
  });
  const db = new PostgresStore(config.databaseUrl);
  await db.init();

  const submissions = new SubmissionService(
    cache,
    db,
    config.submissionBatchSize,
    config.submissionFlushIntervalMs
  );
  const auth = new AuthService(cache);
  const ai = new AiService(config, cache);
  const loadGuard = new LoadGuard(config.maxEventLoopLagMs);

  await app.register(helmet, { contentSecurityPolicy: false });
  await app.register(cors, { origin: true });
  await app.register(etag);
  await app.register(compress, { global: true, threshold: 1024 });

  // Event-loop lag load shedding for non-health routes
  app.addHook('onRequest', async (request, reply) => {
    if (request.url === '/health' || request.url === '/ready' || request.url === '/metrics') {
      return;
    }
    if (loadGuard.isOverloaded()) {
      reply.header('Retry-After', '2');
      return reply.code(503).send({
        error: 'Service Temporarily Overloaded',
        message: 'Server is shedding load; please retry shortly.',
      });
    }
  });

  // Distributed / local rate limiting
  app.addHook(
    'onRequest',
    createRateLimitHook(cache, {
      maxRequests: config.rateLimitMax,
      windowMs: config.rateLimitWindowMs,
    })
  );

  // Liveness probe
  app.get('/health', async () => ({
    status: 'ok',
    pid: process.pid,
    uptimeSec: Math.round(process.uptime()),
  }));

  // Readiness probe
  app.get('/ready', async (_request, reply) => {
    const ready = questionBank.getTotalQuestions() > 0 && !loadGuard.isOverloaded();
    if (!ready) {
      return reply.code(503).send({
        status: 'not_ready',
        questionsLoaded: questionBank.getTotalQuestions(),
        eventLoopLagMs: loadGuard.getEventLoopLagMs(),
      });
    }
    return {
      status: 'ready',
      questionsLoaded: questionBank.getTotalQuestions(),
      examsLoaded: questionBank.getTotalExams(),
      redisConnected: cache.isRedisConnected(),
      postgresConnected: db.isConnected(),
    };
  });

  // Operational metrics
  app.get('/metrics', async () => {
    const mem = process.memoryUsage();
    return {
      pid: process.pid,
      uptimeSec: Math.round(process.uptime()),
      eventLoopLagMs: loadGuard.getEventLoopLagMs(),
      questionsLoaded: questionBank.getTotalQuestions(),
      examsLoaded: questionBank.getTotalExams(),
      submissionsProcessed: submissions.getTotalProcessed(),
      submissionsPendingFlush: submissions.getPendingQueueSize(),
      redisConnected: cache.isRedisConnected(),
      postgresConnected: db.isConnected(),
      memoryRssMb: Math.round((mem.rss / 1024 / 1024) * 100) / 100,
      memoryHeapUsedMb: Math.round((mem.heapUsed / 1024 / 1024) * 100) / 100,
    };
  });

  // Pre-serialized exam catalog
  app.get('/api/v1/exams', async (_request, reply) => {
    reply
      .header('Content-Type', 'application/json; charset=utf-8')
      .header('Cache-Control', 'public, max-age=300, stale-while-revalidate=600');
    return reply.send(questionBank.getSerializedCatalog());
  });

  // Pre-serialized exam questions (zero JSON.stringify per request)
  app.get<{ Params: { examId: string } }>(
    '/api/v1/exams/:examId/questions',
    async (request, reply) => {
      const { examId } = request.params;
      const payload = questionBank.getSerializedExamPayload(examId);
      if (!payload) {
        return reply.code(404).send({ error: 'Exam not found', examId });
      }
      reply
        .header('Content-Type', 'application/json; charset=utf-8')
        .header('Cache-Control', 'public, max-age=300, stale-while-revalidate=600');
      return reply.send(payload);
    }
  );

  // High-throughput idempotent exam submission
  app.post<{ Params: { examId: string }; Body: ExamSubmissionRequest }>(
    '/api/v1/exams/:examId/submissions',
    {
      schema: {
        body: {
          type: 'object',
          required: ['selectedAnswers'],
          properties: {
            userId: { type: 'string', maxLength: 128 },
            selectedAnswers: { type: 'object' },
            durationSeconds: { type: 'number', minimum: 0 },
            marksPerCorrect: { type: 'number', minimum: 0 },
            negativeMarks: { type: 'number', minimum: 0 },
          },
        },
      },
    },
    async (request, reply) => {
      const { examId } = request.params;
      const questions = questionBank.getQuestionsForExam(examId);
      if (!questions) {
        return reply.code(404).send({ error: 'Exam not found', examId });
      }

      const idempotencyKey = request.headers['x-idempotency-key'] as string | undefined;
      const { record, deduplicated } = await submissions.submitExam(
        examId,
        questions,
        request.body,
        idempotencyKey
      );

      return reply.code(deduplicated ? 200 : 201).send({
        deduplicated,
        result: record,
      });
    }
  );

  // Live exam stats
  app.get<{ Params: { examId: string } }>(
    '/api/v1/exams/:examId/stats',
    async (request, reply) => {
      const { examId } = request.params;
      if (!questionBank.getQuestionsForExam(examId)) {
        return reply.code(404).send({ error: 'Exam not found', examId });
      }
      return submissions.getExamStats(examId);
    }
  );

  // Auth routes with strict single-device session locking
  app.post<{
    Body: { name: string; phone: string; email?: string; password: string; deviceId: string };
  }>('/api/v1/auth/register', async (request, reply) => {
    const res = await auth.register(request.body);
    if (!res.ok) return reply.code(res.status).send({ error: res.error });
    return reply.code(res.status).send({ user: res.user, sessionToken: res.sessionToken });
  });

  app.post<{
    Body: { identifier: string; password: string; deviceId: string };
  }>('/api/v1/auth/login', async (request, reply) => {
    const res = await auth.loginWithPassword(request.body);
    if (!res.ok) return reply.code(res.status).send({ error: res.error });
    return reply.code(res.status).send({ user: res.user, sessionToken: res.sessionToken });
  });

  app.post<{ Body: { identifier: string } }>('/api/v1/auth/otp/send', async (request, reply) => {
    const res = await auth.sendOtp(request.body?.identifier || '');
    return reply.code(res.status).send(res);
  });

  app.post<{
    Body: { identifier: string; otp: string; deviceId: string };
  }>('/api/v1/auth/otp/verify', async (request, reply) => {
    const res = await auth.loginWithOtp(request.body);
    if (!res.ok) return reply.code(res.status).send({ error: res.error });
    return reply.code(res.status).send({ user: res.user, sessionToken: res.sessionToken });
  });

  app.post<{ Body: { phone: string; deviceId: string } }>(
    '/api/v1/auth/logout',
    async (request, reply) => {
      const res = await auth.logout(request.body);
      return reply.code(200).send(res);
    }
  );

  app.post<{ Body: { phone: string; deviceId: string; sessionToken: string } }>(
    '/api/v1/auth/session/validate',
    async (request, reply) => {
      const valid = await auth.validateSession(request.body);
      return reply.code(valid ? 200 : 401).send({ valid });
    }
  );

  // Server-side authentication guard for all AI endpoints
  const requireAuth = async (request: any, reply: any): Promise<string | null> => {
    const authHeader = (request.headers['authorization'] as string | undefined) || '';
    const sessionToken = authHeader.startsWith('Bearer ') ? authHeader.slice(7).trim() : '';
    const phone = ((request.headers['x-user-phone'] as string | undefined) || '').trim();
    const deviceId = ((request.headers['x-device-id'] as string | undefined) || '').trim();

    if (!sessionToken || !phone || !deviceId) {
      reply.code(401).send({
        error: 'Authentication required. Please register or log in to access the AI module.',
      });
      return null;
    }

    const valid = await auth.validateSession({ phone, deviceId, sessionToken });
    if (!valid) {
      reply.code(401).send({
        error: 'Invalid or expired session. Please log in again.',
      });
      return null;
    }
    return phone;
  };

  app.get('/api/v1/ai/status', async (request, reply) => {
    const userPhone = await requireAuth(request, reply);
    if (!userPhone) return;
    const remainingQuota = await ai.getRemainingQuota(userPhone);
    return {
      geminiConfigured: ai.isGeminiConfigured(),
      googleSearchConfigured: ai.isGoogleSearchConfigured(),
      dailyQuota: config.aiDailyQuota,
      remainingQuota,
      fastModel: config.geminiFastModel,
      proModel: config.geminiProModel,
    };
  });

  app.post<{
    Body: {
      subject?: string;
      topic: string;
      subtopic?: string;
      count?: number;
      difficulty?: string;
      examType?: string;
      format?: string;
      includeRationales?: boolean;
      includeReferences?: boolean;
      customInstructions?: string;
    };
  }>('/api/v1/ai/generate-mcqs', async (request, reply) => {
    const userPhone = await requireAuth(request, reply);
    if (!userPhone) return;
    const res = await ai.generateMcqs(userPhone, request.body || { topic: '' });
    if (!res.ok) {
      return reply.code(res.status).send({ error: res.error, errorCode: res.errorCode });
    }
    return {
      ...res.data,
      cached: res.cached,
      modelUsed: res.modelUsed,
      remainingQuota: res.remainingQuota,
    };
  });

  app.post<{ Body: { questionText: string; context?: string } }>(
    '/api/v1/ai/solve-mcq',
    async (request, reply) => {
      const userPhone = await requireAuth(request, reply);
      if (!userPhone) return;
      const res = await ai.solveMcq(userPhone, request.body || { questionText: '' });
      if (!res.ok) {
        return reply.code(res.status).send({ error: res.error, errorCode: res.errorCode });
      }
      return {
        solution: res.data,
        cached: res.cached,
        modelUsed: res.modelUsed,
        remainingQuota: res.remainingQuota,
      };
    }
  );

  app.post<{
    Body: {
      imageBase64?: string;
      mimeType?: string;
      documentText?: string;
      instructions?: string;
    };
  }>(
    '/api/v1/ai/scan',
    { bodyLimit: 10 * 1024 * 1024 },
    async (request, reply) => {
      const userPhone = await requireAuth(request, reply);
      if (!userPhone) return;
      const res = await ai.scanQuestions(userPhone, request.body || {});
      if (!res.ok) {
        return reply.code(res.status).send({ error: res.error, errorCode: res.errorCode });
      }
      return {
        ...res.data,
        cached: res.cached,
        modelUsed: res.modelUsed,
        remainingQuota: res.remainingQuota,
      };
    }
  );

  app.post<{ Body: { query: string; focus?: string } }>(
    '/api/v1/ai/research',
    async (request, reply) => {
      const userPhone = await requireAuth(request, reply);
      if (!userPhone) return;
      const res = await ai.liveResearch(userPhone, request.body || { query: '' });
      if (!res.ok) {
        return reply.code(res.status).send({ error: res.error, errorCode: res.errorCode });
      }
      return {
        research: res.data,
        cached: res.cached,
        modelUsed: res.modelUsed,
        remainingQuota: res.remainingQuota,
      };
    }
  );

  app.post<{ Body: { message: string; history?: Array<{ role: string; text: string }> } }>(
    '/api/v1/ai/chat',
    async (request, reply) => {
      const userPhone = await requireAuth(request, reply);
      if (!userPhone) return;
      const res = await ai.chat(userPhone, request.body || { message: '' });
      if (!res.ok) {
        return reply.code(res.status).send({ error: res.error, errorCode: res.errorCode });
      }
      return {
        reply: res.data.reply,
        modelUsed: res.modelUsed,
        remainingQuota: res.remainingQuota,
      };
    }
  );

  app.get('/api/v1/ai/saved-questions', async (request, reply) => {
    const userPhone = await requireAuth(request, reply);
    if (!userPhone) return;
    const items = await ai.listSavedQuestions(userPhone);
    return { items };
  });

  app.post<{
    Body: {
      subject: string;
      question: string;
      options: string[];
      correctIndex: number;
      detailedRationale: string;
      whyOthersIncorrect: string[];
      importantExamPoints: string;
      clinicalApplication: string;
      reference: string;
    };
  }>('/api/v1/ai/saved-questions', async (request, reply) => {
    const userPhone = await requireAuth(request, reply);
    if (!userPhone) return;
    const saved = await ai.saveQuestion(userPhone, request.body);
    return reply.code(201).send({ item: saved });
  });

  app.delete<{ Params: { id: string } }>(
    '/api/v1/ai/saved-questions/:id',
    async (request, reply) => {
      const userPhone = await requireAuth(request, reply);
      if (!userPhone) return;
      const deleted = await ai.deleteSavedQuestion(userPhone, request.params.id);
      return reply.code(deleted ? 200 : 404).send({ deleted });
    }
  );

  // Admin monitoring endpoint (protected by ADMIN_API_KEY)
  app.get('/api/v1/admin/metrics', async (request, reply) => {
    const adminKey = request.headers['x-admin-key'] as string | undefined;
    if (!config.adminApiKey || adminKey !== config.adminApiKey) {
      return reply.code(403).send({ error: 'Forbidden: valid X-Admin-Key required' });
    }
    const mem = process.memoryUsage();
    return {
      uptimeSec: Math.round(process.uptime()),
      eventLoopLagMs: loadGuard.getEventLoopLagMs(),
      questionsLoaded: questionBank.getTotalQuestions(),
      examsLoaded: questionBank.getTotalExams(),
      submissionsProcessed: submissions.getTotalProcessed(),
      geminiConfigured: ai.isGeminiConfigured(),
      redisConnected: cache.isRedisConnected(),
      postgresConnected: db.isConnected(),
      memoryRssMb: Math.round((mem.rss / 1024 / 1024) * 100) / 100,
    };
  });

  app.addHook('onClose', async () => {
    loadGuard.stop();
    await submissions.shutdown();
    await db.close();
    await cache.close();
  });

  return { app, questionBank, cache, db, submissions, loadGuard };
}
