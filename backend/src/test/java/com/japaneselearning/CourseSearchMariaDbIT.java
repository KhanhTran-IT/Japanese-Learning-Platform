package com.japaneselearning;

import com.japaneselearning.module_course.dto.publics.CoursePublicRes;
import com.japaneselearning.module_course.service.CoursePublicService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Real MariaDB Integration Tests for V23 course catalog & FULLTEXT search optimization.
 * Verifies index creation, EXPLAIN query plans (FULLTEXT + B-Tree), publication boundaries,
 * multilingual Japanese/Vietnamese/English search, and deterministic pagination on MariaDB 10.11.
 */
@SpringBootTest
@ActiveProfiles("mariadb-it")
@EnabledIfEnvironmentVariable(named = "RUN_MARIADB_IT", matches = "true")
public class CourseSearchMariaDbIT {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private CoursePublicService coursePublicService;

    @Test
    @DisplayName("MariaDB V23: Verify B-Tree & FULLTEXT indexes, EXPLAIN plans, multilingual search, and deterministic pagination")
    void mariaDbFullTextAndCatalogSearch_VerifyIndexesPlansAndBehavior() {
        List<Map<String, Object>> courseIndexes = jdbcTemplate.queryForList(
                "SELECT index_name, index_type FROM information_schema.statistics " +
                "WHERE table_schema = DATABASE() AND table_name = 'courses'");
        assertThat(courseIndexes)
                .extracting(m -> String.valueOf(m.get("index_name")))
                .contains("idx_courses_status_level_type_id", "idx_courses_status_type_id", "ft_courses_search");

        List<Map<String, Object>> lessonIndexes = jdbcTemplate.queryForList(
                "SELECT index_name, index_type FROM information_schema.statistics " +
                "WHERE table_schema = DATABASE() AND table_name = 'lessons'");
        assertThat(lessonIndexes)
                .extracting(m -> String.valueOf(m.get("index_name")))
                .contains("idx_lessons_course_status", "ft_lessons_search");

        String tag = "mdbsearch" + System.currentTimeMillis();
        String teacherEmail = "teacher_" + tag + "@example.com";
        jdbcTemplate.update(
                "INSERT INTO users (full_name, email, password_hash, status) VALUES (?, ?, ?, 'ACTIVE')",
                "Yamada Sensei", teacherEmail, "$2a$10$abcdefghijklmnopqrstuv");
        Long teacherId = jdbcTemplate.queryForObject(
                "SELECT id FROM users WHERE email = ?", Long.class, teacherEmail);

        try {
            // Seed multilingual published courses + draft course + published/draft lessons
            jdbcTemplate.update(
                    "INSERT INTO courses (teacher_id, title, slug, short_description, description, level, course_type, status, total_students) " +
                    "VALUES (?, ?, ?, ?, ?, 'N5', 'FREE', 'PUBLISHED', 100)",
                    teacherId,
                    "Khóa học Tiếng Nhật N5 Cơ bản " + tag,
                    "n5-co-ban-" + tag,
                    "Ngữ pháp và từ vựng sơ cấp",
                    "Covers fundamental grammar and dakuten reading");

            jdbcTemplate.update(
                    "INSERT INTO courses (teacher_id, title, slug, short_description, description, level, course_type, status, total_students) " +
                    "VALUES (?, ?, ?, ?, ?, 'N4', 'PAID', 'PUBLISHED', 100)",
                    teacherId,
                    "日本語能力試験N4・文法マスター " + tag,
                    "n4-bunpou-" + tag,
                    "漢字と語彙の徹底演習",
                    "Intermediate keigo and reading comprehension");

            jdbcTemplate.update(
                    "INSERT INTO courses (teacher_id, title, slug, short_description, description, level, course_type, status, total_students) " +
                    "VALUES (?, ?, ?, ?, ?, 'N5', 'FREE', 'DRAFT', 100)",
                    teacherId,
                    "Draft Hidden Grammar " + tag,
                    "draft-hidden-" + tag,
                    "Secret draft grammar",
                    "Must never be returned");

            Long n5CourseId = jdbcTemplate.queryForObject(
                    "SELECT id FROM courses WHERE slug = ?", Long.class, "n5-co-ban-" + tag);
            Long n4CourseId = jdbcTemplate.queryForObject(
                    "SELECT id FROM courses WHERE slug = ?", Long.class, "n4-bunpou-" + tag);

            jdbcTemplate.update(
                    "INSERT INTO course_sections (course_id, title, sort_order, status) VALUES (?, 'Sec 1', 1, 'PUBLISHED')",
                    n5CourseId);
            Long n5SectionId = jdbcTemplate.queryForObject(
                    "SELECT id FROM course_sections WHERE course_id = ? LIMIT 1", Long.class, n5CourseId);

            jdbcTemplate.update(
                    "INSERT INTO lessons (course_id, section_id, title, slug, content, sort_order, is_preview, status) " +
                    "VALUES (?, ?, 'Katakana Pronunciation Drill', ?, ?, 1, false, 'PUBLISHED')",
                    n5CourseId, n5SectionId, "katakana-drill-" + tag, "Katakana loanword practice " + tag);
            jdbcTemplate.update(
                    "INSERT INTO lessons (course_id, section_id, title, slug, content, sort_order, is_preview, status) " +
                    "VALUES (?, ?, 'Unpublished Secret Lesson', ?, 'xyzzyhiddenword', 2, false, 'DRAFT')",
                    n5CourseId, n5SectionId, "secret-lesson-" + tag);

            // 1. Verify MariaDB EXPLAIN query plans use B-Tree and FULLTEXT indexes
            List<Map<String, Object>> catalogExplain = jdbcTemplate.queryForList(
                    "EXPLAIN SELECT c.id FROM courses c " +
                    "WHERE c.status = 'PUBLISHED' AND c.level IN ('N5') AND c.course_type = 'FREE' " +
                    "ORDER BY c.id DESC LIMIT 10");
            assertThat(catalogExplain).isNotEmpty();
            assertThat(String.valueOf(catalogExplain.get(0).get("type"))).isNotEqualToIgnoringCase("ALL");
            assertThat(catalogExplain.get(0).get("key")).isNotNull();

            List<Map<String, Object>> fullTextExplain = jdbcTemplate.queryForList(
                    "EXPLAIN SELECT c.id FROM courses c " +
                    "WHERE c.status = 'PUBLISHED' " +
                    "AND MATCH(c.title, c.short_description, c.description) AGAINST('+grammar*' IN BOOLEAN MODE)");
            assertThat(fullTextExplain).isNotEmpty();
            assertThat(String.valueOf(fullTextExplain.get(0).get("type"))).isEqualToIgnoringCase("fulltext");
            assertThat(String.valueOf(fullTextExplain.get(0).get("key"))).isEqualTo("ft_courses_search");

            List<Map<String, Object>> lessonFullTextExplain = jdbcTemplate.queryForList(
                    "EXPLAIN SELECT l.id FROM lessons l " +
                    "WHERE l.status = 'PUBLISHED' " +
                    "AND MATCH(l.title, l.content) AGAINST('+katakana*' IN BOOLEAN MODE)");
            assertThat(lessonFullTextExplain).isNotEmpty();
            assertThat(String.valueOf(lessonFullTextExplain.get(0).get("type"))).isEqualToIgnoringCase("fulltext");
            assertThat(String.valueOf(lessonFullTextExplain.get(0).get("key"))).isEqualTo("ft_lessons_search");

            // 2. Verify FULLTEXT keyword search respects publication boundary
            Page<CoursePublicRes> englishSearch = coursePublicService.getPublishedCourses(
                    "grammar " + tag, null, null, PageRequest.of(0, 10));
            assertThat(englishSearch.getContent())
                    .extracting(CoursePublicRes::getId)
                    .containsExactly(n5CourseId);

            // 3. Verify published lesson FULLTEXT match works and DRAFT lesson is ignored
            Page<CoursePublicRes> lessonSearch = coursePublicService.getPublishedCourses(
                    "katakana " + tag, null, null, PageRequest.of(0, 10));
            assertThat(lessonSearch.getContent())
                    .extracting(CoursePublicRes::getId)
                    .containsExactly(n5CourseId);

            Page<CoursePublicRes> draftLessonSearch = coursePublicService.getPublishedCourses(
                    "xyzzyhiddenword", null, null, PageRequest.of(0, 10));
            assertThat(draftLessonSearch.getContent()).isEmpty();

            // 4. Verify Vietnamese & Japanese CJK & short token ("N5") multilingual search
            Page<CoursePublicRes> vietnameseSearch = coursePublicService.getPublishedCourses(
                    "Ngữ pháp " + tag, null, null, PageRequest.of(0, 10));
            assertThat(vietnameseSearch.getContent())
                    .extracting(CoursePublicRes::getId)
                    .containsExactly(n5CourseId);

            Page<CoursePublicRes> japaneseSearch = coursePublicService.getPublishedCourses(
                    "文法", "N4", "PAID", PageRequest.of(0, 10));
            assertThat(japaneseSearch.getContent())
                    .extracting(CoursePublicRes::getId)
                    .contains(n4CourseId);

            Page<CoursePublicRes> shortTokenSearch = coursePublicService.getPublishedCourses(
                    "N5", "N5", "FREE", PageRequest.of(0, 10));
            assertThat(shortTokenSearch.getContent())
                    .extracting(CoursePublicRes::getId)
                    .contains(n5CourseId);

            // 5. Verify deterministic pagination with tied totalStudents=100
            Page<CoursePublicRes> p0 = coursePublicService.getPublishedCourses(
                    tag, null, null, PageRequest.of(0, 1, Sort.by(Sort.Order.desc("totalStudents"))));
            Page<CoursePublicRes> p1 = coursePublicService.getPublishedCourses(
                    tag, null, null, PageRequest.of(1, 1, Sort.by(Sort.Order.desc("totalStudents"))));
            assertThat(p0.getTotalElements()).isEqualTo(2L);
            Set<Long> paginatedIds = new HashSet<>();
            paginatedIds.add(p0.getContent().get(0).getId());
            paginatedIds.add(p1.getContent().get(0).getId());
            assertThat(paginatedIds).containsExactlyInAnyOrder(n5CourseId, n4CourseId);
        } finally {
            jdbcTemplate.update("DELETE FROM lessons WHERE slug LIKE ?", "%" + tag);
            jdbcTemplate.update("DELETE FROM course_sections WHERE course_id IN (SELECT id FROM courses WHERE slug LIKE ?)", "%" + tag);
            jdbcTemplate.update("DELETE FROM courses WHERE slug LIKE ?", "%" + tag);
            jdbcTemplate.update("DELETE FROM users WHERE email = ?", teacherEmail);
        }
    }
}
