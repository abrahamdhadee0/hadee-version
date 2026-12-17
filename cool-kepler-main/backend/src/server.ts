import { loadConfig } from './config.js';
import { buildApp } from './app.js';

async function main() {
  const config = loadConfig();
  const { app, questionBank } = await buildApp(config);

  const shutdown = async (signal: string) => {
    console.log(`[worker ${process.pid}] Received ${signal}, draining...`);
    await app.close();
    process.exit(0);
  };

  process.on('SIGTERM', () => void shutdown('SIGTERM'));
  process.on('SIGINT', () => void shutdown('SIGINT'));

  await app.listen({ port: config.port, host: config.host, backlog: 4096 });
  console.log(
    `[worker ${process.pid}] Listening on http://${config.host}:${config.port} ` +
      `(${questionBank.getTotalQuestions()} questions across ${questionBank.getTotalExams()} exams)`
  );
}

main().catch((err) => {
  console.error('Fatal startup error:', err);
  process.exit(1);
});
