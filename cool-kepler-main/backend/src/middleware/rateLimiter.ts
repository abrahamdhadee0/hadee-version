import { monitorEventLoopDelay, IntervalHistogram } from 'node:perf_hooks';
import { FastifyReply, FastifyRequest } from 'fastify';
import { CacheClient } from '../cache/multiTierCache.js';

export class LoadGuard {
  private readonly histogram: IntervalHistogram;
  private readonly maxLagMs: number;

  constructor(maxLagMs: number) {
    this.maxLagMs = maxLagMs;
    this.histogram = monitorEventLoopDelay({ resolution: 20 });
    this.histogram.enable();
  }

  getEventLoopLagMs(): number {
    // p99 lag in milliseconds
    return Math.round((this.histogram.percentile(99) / 1e6) * 100) / 100;
  }

  isOverloaded(): boolean {
    return this.getEventLoopLagMs() > this.maxLagMs;
  }

  stop(): void {
    this.histogram.disable();
  }
}

export function createRateLimitHook(
  cache: CacheClient,
  opts: { maxRequests: number; windowMs: number }
) {
  return async function rateLimitHook(request: FastifyRequest, reply: FastifyReply) {
    // Skip health probes and pre-serialized static exam reads
    if (
      request.url === '/health' ||
      request.url === '/ready' ||
      request.url === '/metrics' ||
      (request.method === 'GET' && request.url.startsWith('/api/v1/exams'))
    ) {
      return;
    }

    const deviceId = request.headers['x-device-id'] as string | undefined;
    const clientIp =
      (request.headers['x-forwarded-for'] as string | undefined)?.split(',')[0]?.trim() ||
      request.ip ||
      'unknown';
    const rateKeySubject = deviceId?.trim() || clientIp;

    const windowBucket = Math.floor(Date.now() / opts.windowMs);
    const key = `rl:${rateKeySubject}:${windowBucket}`;
    const count = await cache.incrWithExpiry(key, opts.windowMs);

    reply.header('X-RateLimit-Limit', opts.maxRequests);
    reply.header('X-RateLimit-Remaining', Math.max(0, opts.maxRequests - count));

    if (count > opts.maxRequests) {
      reply.header('Retry-After', Math.ceil(opts.windowMs / 1000));
      return reply.code(429).send({
        error: 'Too Many Requests',
        message: 'Rate limit exceeded. Please retry shortly.',
      });
    }
  };
}
