package com.japaneselearning.common.audit;

import com.japaneselearning.common.observability.ObservabilityMetrics;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.transaction.PlatformTransactionManager;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = "app.audit.outbox.poll-interval-ms=3600000")
@DirtiesContext(classMode = DirtiesContext.ClassMode.BEFORE_EACH_TEST_METHOD)
class AuditOutboxConcurrencyH2IT {

    @Autowired
    private AuditOutboxRepository outboxRepository;

    @Autowired
    private AuditLogRepository auditLogRepository;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void setUp() {
        outboxRepository.deleteAll();
    }

    @Test
    @DisplayName("Multiple instances polling concurrently recover each outbox event exactly once")
    void multiInstanceConcurrentRecovery_RecoversEachEventExactlyOnce() throws Exception {
        LocalDateTime now = LocalDateTime.now(Clock.systemUTC());
        List<String> eventIds = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            String eventId = "h2-concurrent-evt-" + i;
            eventIds.add(eventId);
            outboxRepository.saveAndFlush(AuditOutbox.builder()
                    .eventId(eventId)
                    .actorEmail("user" + i + "@example.com")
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

        int workers = 4;
        ExecutorService pool = Executors.newFixedThreadPool(workers);
        CountDownLatch startGate = new CountDownLatch(1);
        List<Future<?>> futures = new ArrayList<>();
        ObservabilityMetrics metrics = new ObservabilityMetrics(new SimpleMeterRegistry());

        for (int w = 0; w < workers; w++) {
            final String instanceId = "h2-instance-" + w;
            AuditOutboxService workerService = new AuditOutboxService(
                    outboxRepository, auditLogRepository, metrics, null, Clock.systemUTC(), transactionManager, instanceId);
            futures.add(pool.submit(() -> {
                startGate.await();
                workerService.processPendingOutboxEvents();
                return null;
            }));
        }

        startGate.countDown();
        for (Future<?> f : futures) {
            f.get();
        }
        pool.shutdown();

        for (String eventId : eventIds) {
            Integer count = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM audit_logs WHERE event_id = ?", Integer.class, eventId);
            assertThat(count).as("event_id %s must be persisted exactly once", eventId).isEqualTo(1);
        }

        assertThat(outboxRepository.countByStatus(AuditOutboxStatus.PENDING)).isZero();
        assertThat(outboxRepository.countByStatus(AuditOutboxStatus.PROCESSED)).isEqualTo(20);
    }

    @Test
    @DisplayName("Expired lease from crashed instance is reclaimed and recovered idempotently")
    void expiredLeaseAndIdempotentRecovery_WorkSafely() {
        LocalDateTime now = LocalDateTime.now(Clock.systemUTC());
        String expiredEventId = "h2-expired-evt";
        String duplicateEventId = "h2-dup-evt";

        // 1. Crashed instance left an expired lease
        outboxRepository.saveAndFlush(AuditOutbox.builder()
                .eventId(expiredEventId)
                .action(AuditAction.USER_LOCK)
                .critical(true)
                .outcome(AuditOutcome.SUCCESS)
                .status(AuditOutboxStatus.PENDING)
                .claimedBy("crashed-instance")
                .claimedAt(now.minusMinutes(5))
                .leaseExpiresAt(now.minusMinutes(2))
                .retryCount(0)
                .maxRetries(5)
                .nextRetryAt(now.minusMinutes(5))
                .eventCreatedAt(now.minusMinutes(5))
                .createdAt(now)
                .updatedAt(now)
                .build());

        // 2. Duplicate event already persisted in audit_logs
        auditLogRepository.saveAndFlush(AuditLog.builder()
                .eventId(duplicateEventId)
                .action(AuditAction.ORDER_CREATE)
                .outcome(AuditOutcome.SUCCESS)
                .createdAt(now.minusMinutes(3))
                .build());
        outboxRepository.saveAndFlush(AuditOutbox.builder()
                .eventId(duplicateEventId)
                .action(AuditAction.ORDER_CREATE)
                .critical(true)
                .outcome(AuditOutcome.SUCCESS)
                .status(AuditOutboxStatus.PENDING)
                .retryCount(0)
                .maxRetries(5)
                .nextRetryAt(now.minusMinutes(1))
                .eventCreatedAt(now.minusMinutes(3))
                .createdAt(now)
                .updatedAt(now)
                .build());

        ObservabilityMetrics metrics = new ObservabilityMetrics(new SimpleMeterRegistry());
        AuditOutboxService healthyWorker = new AuditOutboxService(
                outboxRepository, auditLogRepository, metrics, null, Clock.systemUTC(), transactionManager, "healthy-instance");

        healthyWorker.processPendingOutboxEvents();

        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM audit_logs WHERE event_id = ?", Integer.class, expiredEventId)).isEqualTo(1);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM audit_logs WHERE event_id = ?", Integer.class, duplicateEventId)).isEqualTo(1);
        assertThat(outboxRepository.countByStatus(AuditOutboxStatus.PENDING)).isZero();
    }
}
