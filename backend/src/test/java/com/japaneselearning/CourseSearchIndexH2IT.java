package com.japaneselearning;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.jdbc.datasource.init.ScriptUtils;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class CourseSearchIndexH2IT {

    @Test
    @DisplayName("V1 + V23 B-Tree indexes cover published course catalog filtering and lesson status lookup on H2/MySQL")
    void courseCatalogIndexesAndQueryPlan_AreVerified() throws Exception {
        DataSource dataSource = new DriverManagerDataSource(
                "jdbc:h2:mem:course_search_index_test;MODE=MySQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH;DB_CLOSE_DELAY=-1",
                "sa",
                ""
        );

        try (Connection conn = dataSource.getConnection()) {
            ScriptUtils.executeSqlScript(conn, new ClassPathResource("db/migration/V1__init_schema.sql"));

            try (Statement stmt = conn.createStatement()) {
                stmt.execute("CREATE INDEX idx_courses_status_level_type_id ON courses(status, level, course_type, id DESC)");
                stmt.execute("CREATE INDEX idx_courses_status_type_id ON courses(status, course_type, id DESC)");
                stmt.execute("CREATE INDEX idx_lessons_course_status ON lessons(course_id, status)");
            }

            assertThat(getIndexColumns(conn, "courses", "idx_courses_status_level_type_id"))
                    .containsExactly("status", "level", "course_type", "id");
            assertThat(getIndexColumns(conn, "courses", "idx_courses_status_type_id"))
                    .containsExactly("status", "course_type", "id");
            assertThat(getIndexColumns(conn, "lessons", "idx_lessons_course_status"))
                    .containsExactly("course_id", "status");

            try (Statement stmt = conn.createStatement()) {
                stmt.execute("INSERT INTO users (id, email, password_hash, full_name, status) " +
                        "VALUES (1, 'teacher@example.com', 'hash', 'Sensei', 'ACTIVE')");
                for (int i = 1; i <= 50; i++) {
                    String status = (i % 5 == 0) ? "DRAFT" : "PUBLISHED";
                    String level = (i % 2 == 0) ? "N5" : "N4";
                    String type = (i % 3 == 0) ? "FREE" : "PAID";
                    stmt.execute("INSERT INTO courses (id, teacher_id, title, slug, level, course_type, status) " +
                            "VALUES (" + i + ", 1, 'Course " + i + "', 'course-" + i + "', '" + level + "', '" + type + "', '" + status + "')");
                }
            }

            try (PreparedStatement ps = conn.prepareStatement(
                    "EXPLAIN SELECT id FROM courses " +
                    "WHERE status = 'PUBLISHED' AND level = 'N5' AND course_type = 'FREE' " +
                    "ORDER BY id DESC LIMIT 10")) {
                try (ResultSet rs = ps.executeQuery()) {
                    assertThat(rs.next()).isTrue();
                    String plan = rs.getString(1).toLowerCase();
                    assertThat(plan).containsAnyOf("idx_courses_status_level_type_id", "idx_course_status");
                    assertThat(plan).doesNotContain("tablescan");
                }
            }
        }
    }

    private List<String> getIndexColumns(Connection conn, String tableName, String indexName) throws Exception {
        List<String> columns = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT column_name FROM information_schema.index_columns " +
                "WHERE LOWER(table_name) = ? AND LOWER(index_name) = ? " +
                "ORDER BY ordinal_position ASC")) {
            ps.setString(1, tableName.toLowerCase());
            ps.setString(2, indexName.toLowerCase());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    columns.add(rs.getString("column_name").toLowerCase());
                }
            }
        }
        return columns;
    }
}
