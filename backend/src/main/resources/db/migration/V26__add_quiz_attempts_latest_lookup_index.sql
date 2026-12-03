-- V26: Composite index for database-side latest-attempt-per-quiz lookup and attempt counting
CREATE INDEX idx_quiz_attempts_user_quiz_started_id
    ON quiz_attempts (user_id, quiz_id, started_at DESC, id DESC);
