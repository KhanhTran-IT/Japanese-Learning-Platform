package com.japaneselearning;

import com.japaneselearning.common.audit.AuditAction;
import com.japaneselearning.common.audit.AuditLog;
import com.japaneselearning.common.audit.AuditLogRepository;
import com.japaneselearning.common.audit.AuditOutbox;
import com.japaneselearning.common.audit.AuditOutboxRepository;
import com.japaneselearning.common.audit.AuditOutboxService;
import com.japaneselearning.common.audit.AuditOutboxStatus;
import com.japaneselearning.common.audit.AuditOutcome;
import com.japaneselearning.common.observability.ObservabilityMetrics;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.PlatformTransactionManager;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Real MariaDB Integration Tests for V25 multi-instance AuditOutboxService horizontal scaling.
 * Verifies V25 schema/constraints, concurrent atomic claim/lease across 4 worker instances,
 * expired lease takeover, and idempotent event_id recovery on MariaDB 10.11.
 */
@SpringBootTest(properties = "app.audit.outbox.poll-interval-ms=3600000")
@ActiveProfiles("mariadb-it")
@EnabledIfEnvironmentVariable(named = "RUN_MARIADB_IT", matches = "true")
public class AuditOutboxMariaDbConcurrencyIT {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private AuditOutboxRepository outboxRepository;

    @Autowired
    private AuditLogRepository auditLogRepository;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Test
    @DisplayName("MariaDB V25: Verify lease/idempotency schema, concurrent 4-instance recovery, and expired lease takeover")
    void mariaDbConcurrentMultiInstanceRecovery_ExactOnceAndIdempotent() throws Exception {
        // 1. Verify V25 indexes & constraints on MariaDB
        List<Map<String, Object>> auditLogIndexes = jdbcTemplate.queryForList(
                "SELECT index_name FROM information_schema.statistics " +
                "WHERE table_schema = DATABASE() AND table_name = 'audit_logs'");
        assertThat(auditLogIndexes)
                .extracting(m -> String.valueOf(m.get("index_name")))
                .contains("uq_audit_logs_event_id");

        List<Map<String, Object>> outboxIndexes = jdbcTemplate.queryForList(
                "SELECT index_name FROM information_schema.statistics " +
                "WHERE table_schema = DATABASE() AND table_name = 'audit_outbox'");
        assertThat(outboxIndexes)
                .extracting(m -> String.valueOf(m.get("index_name")))
                .contains("idx_audit_outbox_claimable");

        String tag = "mdboutbox" + System.currentTimeMillis();
        LocalDateTime now = LocalDateTime.now(Clock.systemUTC());
        List<String> eventIds = new ArrayList<>();

        try {
            // 2. Seed 20 PENDING outbox events + 1 expired lease event
            for (int i = 0; i < 20; i++) {
                String eventId = tag + "-evt-" + i;
                eventIds.add(eventId);
                outboxRepository.saveAndFlush(AuditOutbox.builder()
                        .eventId(eventId)
                        .actorEmail("student_" + tag + "@example.com")
                        .action(AuditAction.PAYMENT_COMPLETED)
                        .critical(true)
                        .outcome(AuditOutcome.SUCCESS)
                        .status(AuditOutboxStatus.PENDING)
                        .retryCount(0)
                        .maxRetries(5)
                        .nextRetryAt(now.minusSeconds(5))
                        .eventCreatedAt(now.minusMinutes(1))
                        .createdAt(now)
                        .updatedAt(now)
                        .build());
            }

            String expiredEventId = tag + "-expired";
            eventIds.add(expiredEventId);
            outboxRepository.saveAndFlush(AuditOutbox.builder()
                    .eventId(expiredEventId)
                    .actorEmail("student_" + tag + "@example.com")
                    .action(AuditAction.USER_LOCK)
                    .critical(true)
                    .outcome(AuditOutcome.SUCCESS)
                    .status(AuditOutboxStatus.PENDING)
                    .claimedBy("crashed-node")
                    .claimedAt(now.minusMinutes(10))
                    .leaseExpiresAt(now.minusMinutes(2))
                    .retryCount(0)
                    .maxRetries(5)
                    .nextRetryAt(now.minusMinutes(10))
                    .eventCreatedAt(now.minusMinutes(10))
                    .createdAt(now)
                    .updatedAt(now)
                    .build());

            // 3. Run 4 concurrent worker instances against MariaDB 10.11
            int workers = 4;
            ExecutorService pool = Executors.newFixedThreadPool(workers);
            CountDownLatch startGate = new CountDownLatch(1);
            List<Future<?>> futures = new ArrayList<>();
            ObservabilityMetrics metrics = new ObservabilityMetrics(new SimpleMeterRegistry());

            for (int w = 0; w < workers; w++) {
                final String instanceId = "mdb-instance-" + w;
                AuditOutboxService worker = new AuditOutboxService(
                        outboxRepository, auditLogRepository, metrics, null, Clock.systemUTC(), transactionManager, instanceId);
                futures.add(pool.submit(() -> {
                    startGate.await();
                    worker.processPendingOutboxEvents();
                    return null;
                }));
            }

            startGate.countDown();
            for (Future<?> f : futures) {
                f.get();
            }
            pool.shutdown();

            // 4. Assert exact-once recovery in audit_logs and PROCESSED status in audit_outbox
            for (String eventId : eventIds) {
                Integer logCount = jdbcTemplate.queryForObject(
                        "SELECT COUNT(*) FROM audit_logs WHERE event_id = ?", Integer.class, eventId);
                assertThat(logCount).as("MariaDB audit_logs count for %s", eventId).isEqualTo(1);

                String outboxStatus = jdbcTemplate.queryForObject(
                        "SELECT status FROM audit_outbox WHERE event_id = ?", String.class, eventId);
                assertThat(outboxStatus).isEqualTo("PROCESSED");
            }

            // 5. Idempotency check: if a duplicate PENDING outbox row appears for an existing event_id, recovery marks PROCESSED without error
            String dupEventId = tag + "-dup";
            auditLogRepository.saveAndFlush(AuditLog.builder()
                    .eventId(dupEventId)
                    .action(AuditAction.ORDER_CREATE)
                    .outcome(AuditOutcome.SUCCESS)
                    .createdAt(now.minusMinutes(2))
                    .build());
            outboxRepository.saveAndFlush(AuditOutbox.builder()
                    .eventId(dupEventId)
                    .action(AuditAction.ORDER_CREATE)
                    .critical(true)
                    .outcome(AuditOutcome.SUCCESS)
                    .status(AuditOutboxStatus.PENDING)
                    .retryCount(0)
                    .maxRetries(5)
                    .nextRetryAt(now.minusSeconds(5))
                    .eventCreatedAt(now.minusMinutes(2))
                    .createdAt(now)
                    .updatedAt(now)
                    .build());

            AuditOutboxService idempotentWorker = new AuditOutboxService(
                    outboxRepository, auditLogRepository, metrics, null, Clock.systemUTC(), transactionManager, "mdb-idempotent");
            idempotentWorker.processPendingOutboxEvents();

            assertThat(jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM audit_logs WHERE event_id = ?", Integer.class, dupEventId)).isEqualTo(1);
            assertThat(jdbcTemplate.queryForObject(
                    "SELECT status FROM audit_outbox WHERE event_id = ?", String.class, dupEventId)).isEqualTo("PROCESSED");
        } finally {
            jdbcTemplate.update("DELETE FROM audit_outbox WHERE event_id LIKE ?", tag + "%");
            jdbcTemplate.update("DELETE FROM audit_logs WHERE event_id LIKE ?", tag + "%");
        }
    }
}
