-- High-concurrency PostgreSQL schema for Nursing Exam MCQ Backend
-- Designed for 50,000+ concurrent users with partitioned submissions and indexed lookups.

CREATE TABLE IF NOT EXISTS exam_submissions (
    submission_id UUID NOT NULL,
    idempotency_key VARCHAR(128) NOT NULL,
    exam_id VARCHAR(128) NOT NULL,
    user_id VARCHAR(128) NOT NULL,
    total_questions INT NOT NULL,
    correct_count INT NOT NULL,
    wrong_count INT NOT NULL,
    unattempted_count INT NOT NULL,
    final_score DOUBLE PRECISION NOT NULL,
    max_score DOUBLE PRECISION NOT NULL,
    accuracy_percent DOUBLE PRECISION NOT NULL,
    duration_seconds INT NOT NULL DEFAULT 0,
    submitted_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    PRIMARY KEY (submission_id, submitted_at)
) PARTITION BY RANGE (submitted_at);

-- Default partition for immediate writes; in production create monthly partitions
CREATE TABLE IF NOT EXISTS exam_submissions_default
    PARTITION OF exam_submissions DEFAULT;

-- Unique constraint per idempotency key within partition key
CREATE UNIQUE INDEX IF NOT EXISTS idx_exam_submissions_idempotency
    ON exam_submissions (idempotency_key, submitted_at);

-- Fast leaderboard & user history lookups
CREATE INDEX IF NOT EXISTS idx_exam_submissions_exam_score
    ON exam_submissions (exam_id, final_score DESC, duration_seconds ASC);

CREATE INDEX IF NOT EXISTS idx_exam_submissions_user_history
    ON exam_submissions (user_id, submitted_at DESC);

-- AI Nursing Assistant tables
CREATE TABLE IF NOT EXISTS ai_saved_questions (
    id UUID PRIMARY KEY,
    user_phone VARCHAR(32) NOT NULL,
    subject VARCHAR(128) NOT NULL DEFAULT 'General',
    question_text TEXT NOT NULL,
    options_json JSONB NOT NULL,
    correct_index INT NOT NULL,
    rationale_json JSONB NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_ai_saved_questions_user
    ON ai_saved_questions (user_phone, created_at DESC);

CREATE TABLE IF NOT EXISTS ai_usage_logs (
    id UUID PRIMARY KEY,
    user_phone VARCHAR(32) NOT NULL,
    endpoint VARCHAR(64) NOT NULL,
    model_used VARCHAR(64) NOT NULL,
    total_tokens INT NOT NULL DEFAULT 0,
    cached BOOLEAN NOT NULL DEFAULT FALSE,
    latency_ms INT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_ai_usage_logs_user_date
    ON ai_usage_logs (user_phone, created_at DESC);
