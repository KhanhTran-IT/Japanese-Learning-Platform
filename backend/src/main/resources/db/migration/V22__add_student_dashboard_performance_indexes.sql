-- ============================================================
-- V22: Student Dashboard Performance Indexes
-- Covers:
-- 1. course_enrollments: accessible enrollments overview & deterministic pagination
--    (WHERE user_id = ? AND status IN (...) ORDER BY enrolled_at DESC, id DESC)
-- 2. lesson_progress: completed lesson counts per user & course
--    (WHERE user_id = ? AND is_completed = true)
-- 3. lesson_progress: latest lesson progress lookup per course
--    (WHERE user_id = ? AND lesson_id = ? ORDER BY updated_at DESC, id DESC)
-- ============================================================

CREATE INDEX idx_enrollment_user_status_enrolled
    ON course_enrollments(user_id, status, enrolled_at DESC, id DESC);

CREATE INDEX idx_progress_user_completed_lesson
    ON lesson_progress(user_id, is_completed, lesson_id);

CREATE INDEX idx_progress_user_lesson_updated
    ON lesson_progress(user_id, lesson_id, updated_at DESC, id DESC);
