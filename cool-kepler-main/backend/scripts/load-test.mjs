import http from 'node:http';
import { performance } from 'node:perf_hooks';
import { buildApp } from '../dist/app.js';
import { loadConfig } from '../dist/config.js';

const CONCURRENCY = parseInt(process.env.BENCH_CONCURRENCY || '100', 10);
const TOTAL_REQUESTS = parseInt(process.env.BENCH_REQUESTS || '5000', 10);

async function main() {
  const config = {
    ...loadConfig(),
    port: 0,
    rateLimitMax: 1_000_000,
    maxEventLoopLagMs: 500,
    logLevel: 'silent',
  };

  const { app, questionBank } = await buildApp(config);
  const address = await app.listen({ port: 0, host: '127.0.0.1', backlog: 1024 });
  console.log(
    `Benchmark server listening at ${address} (${questionBank.getTotalQuestions()} questions loaded)`
  );

  const agent = new http.Agent({ keepAlive: true, maxSockets: CONCURRENCY });
  const latencies = [];
  let completed = 0;
  let errors = 0;
  let nextIdx = 0;

  const runWorker = async () => {
    while (true) {
      const idx = nextIdx++;
      if (idx >= TOTAL_REQUESTS) break;

      const isPost = idx % 5 === 0;
      const reqPath = isPost ? '/api/v1/exams/NCLEX_1/submissions' : '/api/v1/exams/NCLEX_1/questions';
      const start = performance.now();

      await new Promise((resolve) => {
        const req = http.request(
          `${address}${reqPath}`,
          {
            method: isPost ? 'POST' : 'GET',
            agent,
            headers: isPost
              ? { 'Content-Type': 'application/json', 'X-Idempotency-Key': `bench-${idx}` }
              : undefined,
          },
          (res) => {
            res.resume();
            res.on('end', () => {
              latencies.push(performance.now() - start);
              if (res.statusCode && res.statusCode >= 400) {
                if (errors === 0) console.error('First error status:', res.statusCode, reqPath);
                errors++;
              }
              completed++;
              resolve();
            });
          }
        );
        req.on('error', () => {
          errors++;
          completed++;
          resolve();
        });
        if (isPost) {
          req.write(JSON.stringify({ userId: `u-${idx}`, selectedAnswers: { '0': 1 } }));
        }
        req.end();
      });
    }
  };

  const t0 = performance.now();
  await Promise.all(Array.from({ length: CONCURRENCY }, () => runWorker()));
  const totalMs = performance.now() - t0;

  latencies.sort((a, b) => a - b);
  const pct = (p) => latencies[Math.min(latencies.length - 1, Math.floor(latencies.length * p))] || 0;
  const rps = Math.round((completed / totalMs) * 1000);

  console.log('\n--- Single-Process Benchmark Results ---');
  console.log(`Concurrency: ${CONCURRENCY} | Requests: ${completed} | Errors: ${errors}`);
  console.log(`Total time:  ${Math.round(totalMs)} ms | Throughput: ${rps} req/sec`);
  console.log(`Latency p50: ${pct(0.5).toFixed(2)} ms | p95: ${pct(0.95).toFixed(2)} ms | p99: ${pct(0.99).toFixed(2)} ms`);

  agent.destroy();
  await app.close();
}

main().catch((err) => {
  console.error(err);
  process.exit(1);
});
