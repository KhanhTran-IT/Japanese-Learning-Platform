-- ============================================================
-- V29: Admin Dashboard Recent-Items Index Support
-- Covers deterministic created_at DESC, id DESC top-N queries
-- ============================================================

CREATE INDEX idx_users_created_at_id
    ON users (created_at DESC, id DESC);

CREATE INDEX idx_courses_created_at_id
    ON courses (created_at DESC, id DESC);
