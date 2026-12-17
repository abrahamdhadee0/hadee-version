import cluster from 'node:cluster';
import { loadConfig } from './config.js';

const config = loadConfig();

if (cluster.isPrimary) {
  console.log(
    `[primary ${process.pid}] Spawning ${config.workers} worker processes on port ${config.port}...`
  );

  for (let i = 0; i < config.workers; i++) {
    cluster.fork();
  }

  let shuttingDown = false;

  cluster.on('exit', (worker, code, signal) => {
    if (!shuttingDown) {
      console.warn(
        `[primary ${process.pid}] Worker ${worker.process.pid} exited (code=${code}, signal=${signal}); respawning...`
      );
      cluster.fork();
    }
  });

  const handleShutdown = (signal: string) => {
    shuttingDown = true;
    console.log(`[primary ${process.pid}] Received ${signal}, shutting down workers...`);
    for (const id in cluster.workers) {
      cluster.workers[id]?.kill(signal as NodeJS.Signals);
    }
  };

  process.on('SIGTERM', () => handleShutdown('SIGTERM'));
  process.on('SIGINT', () => handleShutdown('SIGINT'));
} else {
  void import('./server.js');
}
