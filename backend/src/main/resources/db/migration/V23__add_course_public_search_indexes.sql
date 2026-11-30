-- ============================================================
-- V23: Public Course Catalog & Full-Text Search Indexes
-- Covers:
-- 1. B-Tree composite indexes for published course catalog browsing
--    and level/course_type filtering with deterministic id DESC sort
-- 2. B-Tree index on lessons(course_id, status) for published lesson checks
-- 3. MariaDB InnoDB FULLTEXT indexes on courses and lessons text columns
-- ============================================================

CREATE INDEX idx_courses_status_level_type_id
    ON courses(status, level, course_type, id DESC);

CREATE INDEX idx_courses_status_type_id
    ON courses(status, course_type, id DESC);

CREATE INDEX idx_lessons_course_status
    ON lessons(course_id, status);

CREATE FULLTEXT INDEX ft_courses_search
    ON courses(title, short_description, description);

CREATE FULLTEXT INDEX ft_lessons_search
    ON lessons(title, content);
