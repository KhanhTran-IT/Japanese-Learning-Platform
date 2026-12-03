package com.japaneselearning;

import com.japaneselearning.module_quiz.dto.QuizDiscoveryRes;
import com.japaneselearning.module_quiz.service.QuizLearningService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Real MariaDB Integration Tests for V26 quiz discovery latest-attempt-per-quiz optimization.
 * Verifies index creation, large attempt history handling, deterministic tie-breaking,
 * attempt counts, remaining attempts, publication boundaries, and user isolation on MariaDB 10.11.
 */
@SpringBootTest
@ActiveProfiles("mariadb-it")
@EnabledIfEnvironmentVariable(named = "RUN_MARIADB_IT", matches = "true")
public class QuizDiscoveryMariaDbIT {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private QuizLearningService quizLearningService;

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("MariaDB V26: Verify composite index and getLessonQuizzes with large attempt history")
    void mariaDbQuizDiscovery_LargeAttemptHistoryAndDeterministicLatestAttempt() {
        List<Map<String, Object>> indexes = jdbcTemplate.queryForList(
                "SELECT index_name FROM information_schema.statistics " +
                "WHERE table_schema = DATABASE() AND table_name = 'quiz_attempts'");
        assertThat(indexes)
                .extracting(m -> String.valueOf(m.get("index_name")))
                .contains("idx_quiz_attempts_user_quiz_started_id");

        String tag = "mdbquiz" + System.currentTimeMillis();
        String studentEmail = "student_" + tag + "@example.com";
        String otherEmail = "other_" + tag + "@example.com";

        jdbcTemplate.update(
                "INSERT INTO users (full_name, email, password_hash, status) VALUES (?, ?, ?, 'ACTIVE')",
                "Quiz Student", studentEmail, "$2a$10$abcdefghijklmnopqrstuv");
        jdbcTemplate.update(
                "INSERT INTO users (full_name, email, password_hash, status) VALUES (?, ?, ?, 'ACTIVE')",
                "Other Student", otherEmail, "$2a$10$abcdefghijklmnopqrstuv");

        Long studentId = jdbcTemplate.queryForObject("SELECT id FROM users WHERE email = ?", Long.class, studentEmail);
        Long otherId = jdbcTemplate.queryForObject("SELECT id FROM users WHERE email = ?", Long.class, otherEmail);

        try {
            jdbcTemplate.update(
                    "INSERT INTO courses (teacher_id, title, slug, level, course_type, status) VALUES (?, ?, ?, 'N5', 'FREE', 'PUBLISHED')",
                    otherId, "Quiz Course " + tag, "quiz-course-" + tag);
            Long courseId = jdbcTemplate.queryForObject("SELECT id FROM courses WHERE slug = ?", Long.class, "quiz-course-" + tag);

            jdbcTemplate.update(
                    "INSERT INTO course_enrollments (user_id, course_id, status, progress_percent) VALUES (?, ?, 'ACTIVE', 0)",
                    studentId, courseId);

            jdbcTemplate.update(
                    "INSERT INTO course_sections (course_id, title, sort_order, status) VALUES (?, 'Sec 1', 1, 'PUBLISHED')",
                    courseId);
            Long sectionId = jdbcTemplate.queryForObject("SELECT id FROM course_sections WHERE course_id = ? LIMIT 1", Long.class, courseId);

            jdbcTemplate.update(
                    "INSERT INTO lessons (course_id, section_id, title, slug, sort_order, is_preview, status) VALUES (?, ?, 'Quiz Lesson', ?, 1, false, 'PUBLISHED')",
                    courseId, sectionId, "quiz-lesson-" + tag);
            Long lessonId = jdbcTemplate.queryForObject("SELECT id FROM lessons WHERE slug = ?", Long.class, "quiz-lesson-" + tag);

            jdbcTemplate.update(
                    "INSERT INTO quizzes (course_id, lesson_id, title, max_attempts, passing_score, status) VALUES (?, ?, 'Published Quiz 1', 150, 70.00, 'PUBLISHED')",
                    courseId, lessonId);
            jdbcTemplate.update(
                    "INSERT INTO quizzes (course_id, lesson_id, title, max_attempts, passing_score, status) VALUES (?, ?, 'Draft Quiz', 10, 70.00, 'DRAFT')",
                    courseId, lessonId);

            Long quizId = jdbcTemplate.queryForObject(
                    "SELECT id FROM quizzes WHERE lesson_id = ? AND status = 'PUBLISHED' LIMIT 1", Long.class, lessonId);

            // Seed 100 attempts for studentId (including tied started_at on the last two!) + 20 for otherId
            Instant base = Instant.parse("2026-12-01T00:00:00Z");
            for (int i = 1; i <= 100; i++) {
                Instant started = (i >= 99) ? base.plusSeconds(990) : base.plusSeconds(i * 10L);
                jdbcTemplate.update(
                        "INSERT INTO quiz_attempts (user_id, quiz_id, attempt_number, status, score, passed, started_at) VALUES (?, ?, ?, 'SUBMITTED', ?, ?, ?)",
                        studentId, quizId, i, (i == 100 ? 95.00 : 50.00), (i == 100), Timestamp.from(started));
            }
            for (int i = 1; i <= 20; i++) {
                jdbcTemplate.update(
                        "INSERT INTO quiz_attempts (user_id, quiz_id, attempt_number, status, score, passed, started_at) VALUES (?, ?, ?, 'SUBMITTED', 100.00, true, ?)",
                        otherId, quizId, i, Timestamp.from(base.plusSeconds(2000 + i)));
            }

            Long expectedLatestAttemptId = jdbcTemplate.queryForObject(
                    "SELECT MAX(id) FROM quiz_attempts WHERE user_id = ? AND quiz_id = ?", Long.class, studentId, quizId);

            SecurityContextHolder.getContext().setAuthentication(
                    new UsernamePasswordAuthenticationToken(studentEmail, "pw"));

            List<QuizDiscoveryRes> result = quizLearningService.getLessonQuizzes(lessonId);
            assertThat(result).hasSize(1);

            QuizDiscoveryRes res = result.get(0);
            assertThat(res.getId()).isEqualTo(quizId);
            assertThat(res.getLatestAttemptId()).isEqualTo(expectedLatestAttemptId);
            assertThat(res.getLatestAttemptStatus()).isEqualTo("SUBMITTED");
            assertThat(res.getLatestScore()).isEqualByComparingTo("95.00");
            assertThat(res.getLatestPassed()).isTrue();
            assertThat(res.getRemainingAttempts()).isEqualTo(50L); // 150 max - 100 used
        } finally {
            jdbcTemplate.update("DELETE FROM quiz_attempts WHERE quiz_id IN (SELECT id FROM quizzes WHERE course_id IN (SELECT id FROM courses WHERE slug = ?))", "quiz-course-" + tag);
            jdbcTemplate.update("DELETE FROM quizzes WHERE course_id IN (SELECT id FROM courses WHERE slug = ?)", "quiz-course-" + tag);
            jdbcTemplate.update("DELETE FROM lessons WHERE slug = ?", "quiz-lesson-" + tag);
            jdbcTemplate.update("DELETE FROM course_sections WHERE course_id IN (SELECT id FROM courses WHERE slug = ?)", "quiz-course-" + tag);
            jdbcTemplate.update("DELETE FROM course_enrollments WHERE course_id IN (SELECT id FROM courses WHERE slug = ?)", "quiz-course-" + tag);
            jdbcTemplate.update("DELETE FROM courses WHERE slug = ?", "quiz-course-" + tag);
            jdbcTemplate.update("DELETE FROM users WHERE email IN (?, ?)", studentEmail, otherEmail);
        }
    }
}
