import { describe, it, before, after } from 'node:test';
import assert from 'node:assert/strict';
import path from 'node:path';
import { buildApp, AppContext } from '../app.js';
import { loadConfig } from '../config.js';

describe('Nursing Exam High-Concurrency Backend', () => {
  let ctx: AppContext;

  before(async () => {
    const config = {
      ...loadConfig(),
      assetsDir: path.resolve(process.cwd(), '../app/src/main/assets'),
      rateLimitMax: 50,
      rateLimitWindowMs: 60_000,
    };
    ctx = await buildApp(config);
  });

  after(async () => {
    await ctx.app.close();
  });

  it('serves /health and /ready with loaded question bank', async () => {
    const health = await ctx.app.inject({ method: 'GET', url: '/health' });
    assert.equal(health.statusCode, 200);
    assert.equal(health.json().status, 'ok');

    const ready = await ctx.app.inject({ method: 'GET', url: '/ready' });
    assert.equal(ready.statusCode, 200);
    const body = ready.json();
    assert.equal(body.status, 'ready');
    assert.ok(body.questionsLoaded > 1000, 'Expected >1000 questions loaded from assets');
    assert.ok(body.examsLoaded > 10, 'Expected >10 exams indexed');
  });

  it('returns pre-serialized exam catalog and supports ETag 304', async () => {
    const res1 = await ctx.app.inject({ method: 'GET', url: '/api/v1/exams' });
    assert.equal(res1.statusCode, 200);
    const etag = res1.headers.etag as string;
    assert.ok(etag, 'Expected ETag header');

    const res2 = await ctx.app.inject({
      method: 'GET',
      url: '/api/v1/exams',
      headers: { 'if-none-match': etag },
    });
    assert.equal(res2.statusCode, 304);
  });

  it('serves exam questions and grades idempotent submissions', async () => {
    const qRes = await ctx.app.inject({
      method: 'GET',
      url: '/api/v1/exams/NCLEX_1/questions',
    });
    assert.equal(qRes.statusCode, 200);
    const qBody = qRes.json();
    assert.equal(qBody.examId, 'NCLEX_1');
    assert.ok(qBody.count > 0);

    const firstQuestion = qBody.questions[0];
    const idemKey = 'test-idem-key-001';

    const sub1 = await ctx.app.inject({
      method: 'POST',
      url: '/api/v1/exams/NCLEX_1/submissions',
      headers: { 'x-idempotency-key': idemKey },
      payload: {
        userId: 'nurse-101',
        selectedAnswers: { '0': firstQuestion.correctOptionIndex },
        durationSeconds: 120,
      },
    });
    assert.equal(sub1.statusCode, 201);
    const sub1Body = sub1.json();
    assert.equal(sub1Body.deduplicated, false);
    assert.equal(sub1Body.result.correctCount, 1);

    // Retry with same idempotency key must return 200 deduplicated with same submissionId
    const sub2 = await ctx.app.inject({
      method: 'POST',
      url: '/api/v1/exams/NCLEX_1/submissions',
      headers: { 'x-idempotency-key': idemKey },
      payload: {
        userId: 'nurse-101',
        selectedAnswers: { '0': firstQuestion.correctOptionIndex },
        durationSeconds: 120,
      },
    });
    assert.equal(sub2.statusCode, 200);
    const sub2Body = sub2.json();
    assert.equal(sub2Body.deduplicated, true);
    assert.equal(sub2Body.result.submissionId, sub1Body.result.submissionId);
  });

  it('enforces rate limiting with 429 and Retry-After', async () => {
    let hit429 = false;
    for (let i = 0; i < 60; i++) {
      const res = await ctx.app.inject({
        method: 'POST',
        url: '/api/v1/exams/NCLEX_1/submissions',
        headers: { 'x-forwarded-for': '203.0.113.99' },
        payload: { selectedAnswers: { '0': 1 } },
      });
      if (res.statusCode === 429) {
        hit429 = true;
        assert.ok(res.headers['retry-after']);
        break;
      }
    }
    assert.ok(hit429, 'Expected rate limiter to return 429 after exceeding maxRequests');
  });

  it('enforces single-device login and unlocks after logout', async () => {
    const reg = await ctx.app.inject({
      method: 'POST',
      url: '/api/v1/auth/register',
      payload: {
        name: 'Adnan',
        phone: '9876543210',
        email: 'aadnannazir18@gmail.com',
        password: 'password123',
        deviceId: 'device-A',
      },
    });
    assert.equal(reg.statusCode, 201);
    const { sessionToken } = reg.json();
    assert.ok(sessionToken);

    // Same device can log in
    const sameDevice = await ctx.app.inject({
      method: 'POST',
      url: '/api/v1/auth/login',
      payload: {
        identifier: 'aadnannazir18@gmail.com',
        password: 'password123',
        deviceId: 'device-A',
      },
    });
    assert.equal(sameDevice.statusCode, 200);

    // Second device must be rejected with 409 Conflict
    const secondDevice = await ctx.app.inject({
      method: 'POST',
      url: '/api/v1/auth/login',
      payload: {
        identifier: '9876543210',
        password: 'password123',
        deviceId: 'device-B',
      },
    });
    assert.equal(secondDevice.statusCode, 409);

    // Logout from device-A unlocks the account
    const logoutRes = await ctx.app.inject({
      method: 'POST',
      url: '/api/v1/auth/logout',
      payload: { phone: '9876543210', deviceId: 'device-A' },
    });
    assert.equal(logoutRes.statusCode, 200);

    // Now device-B can log in via OTP
    const otpSend = await ctx.app.inject({
      method: 'POST',
      url: '/api/v1/auth/otp/send',
      payload: { identifier: '9876543210' },
    });
    assert.equal(otpSend.statusCode, 200);
    const { devOtp } = otpSend.json();

    const otpVerifyB = await ctx.app.inject({
      method: 'POST',
      url: '/api/v1/auth/otp/verify',
      payload: { identifier: '9876543210', otp: devOtp, deviceId: 'device-B' },
    });
    assert.equal(otpVerifyB.statusCode, 200);
  });

  it('blocks unauthenticated AI requests with 401 and allows authenticated status/saved-questions', async () => {
    const unauthStatus = await ctx.app.inject({
      method: 'GET',
      url: '/api/v1/ai/status',
    });
    assert.equal(unauthStatus.statusCode, 401);

    const unauthGen = await ctx.app.inject({
      method: 'POST',
      url: '/api/v1/ai/generate-mcqs',
      payload: { topic: 'Cardiac Nursing' },
    });
    assert.equal(unauthGen.statusCode, 401);

    // Register user to obtain valid sessionToken
    const reg = await ctx.app.inject({
      method: 'POST',
      url: '/api/v1/auth/register',
      payload: {
        name: 'AI Tester',
        phone: '9112233445',
        email: 'aitester@example.com',
        password: 'password123',
        deviceId: 'device-ai-1',
      },
    });
    assert.equal(reg.statusCode, 201);
    const { sessionToken } = reg.json();

    const headers = {
      authorization: `Bearer ${sessionToken}`,
      'x-user-phone': '9112233445',
      'x-device-id': 'device-ai-1',
    };

    const authStatus = await ctx.app.inject({
      method: 'GET',
      url: '/api/v1/ai/status',
      headers,
    });
    assert.equal(authStatus.statusCode, 200);
    const statusBody = authStatus.json();
    assert.equal(typeof statusBody.geminiConfigured, 'boolean');
    assert.equal(typeof statusBody.remainingQuota, 'number');

    // Save & list a question
    const saveRes = await ctx.app.inject({
      method: 'POST',
      url: '/api/v1/ai/saved-questions',
      headers,
      payload: {
        subject: 'MSN',
        question: 'Normal serum potassium range?',
        options: ['1.5-2.5 mEq/L', '3.5-5.0 mEq/L', '6.0-7.5 mEq/L', '8.0-9.0 mEq/L'],
        correctIndex: 1,
        detailedRationale: 'Normal adult serum potassium is 3.5 to 5.0 mEq/L.',
        whyOthersIncorrect: ['A is hypokalemia', 'B is correct', 'C is hyperkalemia', 'D is fatal'],
        importantExamPoints: 'Potassium regulates cardiac repolarization.',
        clinicalApplication: 'Monitor ECG in hyperkalemia.',
        reference: 'Brunner & Suddarth',
      },
    });
    assert.equal(saveRes.statusCode, 201);

    const listRes = await ctx.app.inject({
      method: 'GET',
      url: '/api/v1/ai/saved-questions',
      headers,
    });
    assert.equal(listRes.statusCode, 200);
    assert.equal(listRes.json().items.length, 1);

    // Without GEMINI_API_KEY, generate-mcqs returns 503 AI_NOT_CONFIGURED (never fake data)
    if (!statusBody.geminiConfigured) {
      const genRes = await ctx.app.inject({
        method: 'POST',
        url: '/api/v1/ai/generate-mcqs',
        headers,
        payload: { topic: 'Cardiac Nursing', count: 5 },
      });
      assert.equal(genRes.statusCode, 503);
      assert.equal(genRes.json().errorCode, 'AI_NOT_CONFIGURED');
    }
  });
});
