import fs from 'node:fs';
import path from 'node:path';
import os from 'node:os';

function loadDotEnv(): void {
  const envPath = path.resolve(process.cwd(), '.env');
  if (!fs.existsSync(envPath)) return;
  const lines = fs.readFileSync(envPath, 'utf8').split(/\r?\n/);
  for (const raw of lines) {
    const line = raw.trim();
    if (!line || line.startsWith('#')) continue;
    const eq = line.indexOf('=');
    if (eq <= 0) continue;
    const key = line.slice(0, eq).trim();
    let val = line.slice(eq + 1).trim();
    if ((val.startsWith('"') && val.endsWith('"')) || (val.startsWith("'") && val.endsWith("'"))) {
      val = val.slice(1, -1);
    }
    if (process.env[key] === undefined) {
      process.env[key] = val;
    }
  }
}

export interface AppConfig {
  port: number;
  host: string;
  workers: number;
  assetsDir: string;
  redisUrl: string | null;
  databaseUrl: string | null;
  rateLimitMax: number;
  rateLimitWindowMs: number;
  maxEventLoopLagMs: number;
  submissionBatchSize: number;
  submissionFlushIntervalMs: number;
  l1CacheMaxItems: number;
  l1CacheTtlMs: number;
  logLevel: string;
  geminiApiKey: string | null;
  geminiFastModel: string;
  geminiProModel: string;
  googleSearchApiKey: string | null;
  googleSearchCx: string | null;
  aiDailyQuota: number;
  adminApiKey: string | null;
}

export function loadConfig(): AppConfig {
  loadDotEnv();
  const defaultAssetsDir = path.resolve(process.cwd(), '../app/src/main/assets');
  return {
    port: parseInt(process.env.PORT || '8080', 10),
    host: process.env.HOST || '0.0.0.0',
    workers: parseInt(process.env.WORKERS || String(Math.max(1, os.cpus().length)), 10),
    assetsDir: process.env.ASSETS_DIR ? path.resolve(process.env.ASSETS_DIR) : defaultAssetsDir,
    redisUrl: process.env.REDIS_URL || null,
    databaseUrl: process.env.DATABASE_URL || null,
    rateLimitMax: parseInt(process.env.RATE_LIMIT_MAX || '5000', 10),
    rateLimitWindowMs: parseInt(process.env.RATE_LIMIT_WINDOW_MS || '60000', 10),
    maxEventLoopLagMs: parseInt(process.env.MAX_EVENT_LOOP_LAG_MS || '250', 10),
    submissionBatchSize: parseInt(process.env.SUBMISSION_BATCH_SIZE || '2000', 10),
    submissionFlushIntervalMs: parseInt(process.env.SUBMISSION_FLUSH_INTERVAL_MS || '100', 10),
    l1CacheMaxItems: parseInt(process.env.L1_CACHE_MAX_ITEMS || '50000', 10),
    l1CacheTtlMs: parseInt(process.env.L1_CACHE_TTL_MS || '300000', 10),
    logLevel: process.env.LOG_LEVEL || 'warn',
    geminiApiKey: process.env.GEMINI_API_KEY || null,
    geminiFastModel: process.env.GEMINI_FAST_MODEL || 'gemini-3.1-flash-lite',
    geminiProModel: process.env.GEMINI_PRO_MODEL || 'gemini-3-flash-preview',
    googleSearchApiKey: process.env.GOOGLE_SEARCH_API_KEY || null,
    googleSearchCx: process.env.GOOGLE_SEARCH_CX || null,
    aiDailyQuota: parseInt(process.env.AI_DAILY_QUOTA || '100', 10),
    adminApiKey: process.env.ADMIN_API_KEY || null,
  };
}
