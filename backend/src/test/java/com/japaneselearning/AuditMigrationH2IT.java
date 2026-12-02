package com.japaneselearning;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.jdbc.datasource.init.ScriptUtils;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;

import static org.assertj.core.api.Assertions.assertThat;

class AuditMigrationH2IT {

    @Test
    @DisplayName("Flyway V16: Migration V16__create_audit_logs_table.sql executes successfully on H2 (MySQL Mode)")
    void v16AuditMigration_ExecutesSuccessfullyOnH2() throws Exception {
        DataSource dataSource = new DriverManagerDataSource(
                "jdbc:h2:mem:v16_audit_test;MODE=MySQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH;DB_CLOSE_DELAY=-1",
                "sa",
                ""
        );

        try (Connection conn = dataSource.getConnection()) {
            // Run V16 (audit_logs table and indexes)
            ScriptUtils.executeSqlScript(conn, new ClassPathResource("db/migration/V16__create_audit_logs_table.sql"));

            // Verify audit_logs table exists and columns are functional
            try (Statement stmt = conn.createStatement()) {
                stmt.execute("INSERT INTO audit_logs (actor_id, actor_email, actor_role, action, target_type, target_id, outcome, correlation_id, metadata) " +
                             "VALUES (10, 'admin@example.com', 'ADMIN', 'USER_LOCK', 'USER', '20', 'SUCCESS', 'corr-abc-123', '{\"reason\":\"security\"}')");

                ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM audit_logs WHERE action = 'USER_LOCK' AND outcome = 'SUCCESS'");
                assertThat(rs.next()).isTrue();
                assertThat(rs.getInt(1)).isEqualTo(1);

                ResultSet rsRecord = stmt.executeQuery("SELECT actor_email, correlation_id, metadata FROM audit_logs WHERE id = 1");
                assertThat(rsRecord.next()).isTrue();
                assertThat(rsRecord.getString("actor_email")).isEqualTo("admin@example.com");
                assertThat(rsRecord.getString("correlation_id")).isEqualTo("corr-abc-123");
                assertThat(rsRecord.getString("metadata")).contains("security");
            }

            // Run V24 (audit_outbox table and indexes)
            ScriptUtils.executeSqlScript(conn, new ClassPathResource("db/migration/V24__create_audit_outbox_table.sql"));

            try (Statement stmt = conn.createStatement()) {
                stmt.execute("INSERT INTO audit_outbox (event_id, action, critical, outcome, status, retry_count, max_retries, next_retry_at, event_created_at) " +
                             "VALUES ('evt-001', 'PAYMENT_COMPLETED', true, 'SUCCESS', 'PENDING', 0, 5, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)");

                ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM audit_outbox WHERE event_id = 'evt-001' AND status = 'PENDING' AND critical = true");
                assertThat(rs.next()).isTrue();
                assertThat(rs.getInt(1)).isEqualTo(1);
            }

            // Run V25 (horizontal scaling lease & event_id idempotency)
            ScriptUtils.executeSqlScript(conn, new ClassPathResource("db/migration/V25__harden_audit_outbox_for_horizontal_scaling.sql"));

            try (Statement stmt = conn.createStatement()) {
                stmt.execute("UPDATE audit_outbox SET claimed_by = 'worker-1', claimed_at = CURRENT_TIMESTAMP, lease_expires_at = CURRENT_TIMESTAMP WHERE event_id = 'evt-001'");
                ResultSet rsOutbox = stmt.executeQuery("SELECT claimed_by FROM audit_outbox WHERE event_id = 'evt-001'");
                assertThat(rsOutbox.next()).isTrue();
                assertThat(rsOutbox.getString("claimed_by")).isEqualTo("worker-1");

                stmt.execute("INSERT INTO audit_logs (event_id, actor_id, actor_email, actor_role, action, outcome) " +
                             "VALUES ('evt-log-001', 10, 'admin@example.com', 'ADMIN', 'USER_LOCK', 'SUCCESS')");
                ResultSet rsLog = stmt.executeQuery("SELECT COUNT(*) FROM audit_logs WHERE event_id = 'evt-log-001'");
                assertThat(rsLog.next()).isTrue();
                assertThat(rsLog.getInt(1)).isEqualTo(1);
            }
        }
    }
}
