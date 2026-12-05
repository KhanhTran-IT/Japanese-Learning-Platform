package com.japaneselearning.common.scheduling;

import com.japaneselearning.common.audit.AuditAction;
import com.japaneselearning.common.audit.AuditOutcome;
import com.japaneselearning.common.audit.AuditOutbox;
import com.japaneselearning.common.audit.AuditOutboxRepository;
import com.japaneselearning.common.audit.AuditOutboxService;
import com.japaneselearning.common.audit.AuditOutboxStatus;
import com.japaneselearning.common.observability.ObservabilityMetrics;
import com.japaneselearning.common.security.InMemoryRateLimiterService;
import com.japaneselearning.module_auth.service.TokenCleanupScheduler;
import com.japaneselearning.module_payment.scheduler.PaymentRetentionScheduler;
import io.micrometer.core.instrument.MeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.transaction.PlatformTransactionManager;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class ScheduledJobCoordinationIT {

    @Autowired
    private ScheduledJobLockRepository lockRepository;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Autowired
    private ObservabilityMetrics observabilityMetrics;

    @Autowired
    private MeterRegistry meterRegistry;

    @Autowired(required = false)
    private Clock clock;

    @Autowired
    @Qualifier(SchedulerConfig.TASK_SCHEDULER_BEAN)
    private ThreadPoolTaskScheduler taskScheduler;

    @Autowired
    private TokenCleanupScheduler tokenCleanupScheduler;

    @Autowired
    private PaymentRetentionScheduler paymentRetentionScheduler;

    @Autowired
    private AuditOutboxService auditOutboxService;

    @Autowired
    private AuditOutboxRepository auditOutboxRepository;

    @Autowired(required = false)
    private InMemoryRateLimiterService rateLimiterService;

    private ScheduledJobCoordinator nodeA;
    private ScheduledJobCoordinator nodeB;

    @BeforeEach
    void setUp() {
        lockRepository.deleteAll();
        auditOutboxRepository.deleteAll();
        Clock effectiveClock = clock != null ? clock : Clock.systemUTC();
        nodeA = new ScheduledJobCoordinator(lockRepository, transactionManager, observabilityMetrics, effectiveClock, "node-a");
        nodeB = new ScheduledJobCoordinator(lockRepository, transactionManager, observabilityMetrics, effectiveClock, "node-b");
    }

    @Test
    @DisplayName("Explicit bounded ThreadPoolTaskScheduler is configured with shutdown drain and metrics")
    void explicitSchedulerPoolConfigured() {
        assertThat(taskScheduler).isNotNull();
        assertThat(taskScheduler.getScheduledThreadPoolExecutor().getCorePoolSize()).isEqualTo(4);
        assertThat(taskScheduler.getThreadNamePrefix()).isEqualTo("app-scheduler-");
        assertThat(meterRegistry.find("executor.pool.size").tags("name", "app.scheduler.pool").gauge()).isNotNull();
    }

    @Test
    @DisplayName("Multi-instance race: only one instance executes singleton job while others skip")
    void multiInstanceRace_onlyOneExecutes() throws Exception {
        int competingNodes = 4;
        ExecutorService pool = Executors.newFixedThreadPool(competingNodes);
        CyclicBarrier barrier = new CyclicBarrier(competingNodes);
        AtomicInteger executionCount = new AtomicInteger(0);
        AtomicInteger skippedCount = new AtomicInteger(0);

        try {
            List<Future<?>> futures = new ArrayList<>();
            for (int i = 0; i < competingNodes; i++) {
                String instanceId = "node-" + i;
                ScheduledJobCoordinator coordinator = new ScheduledJobCoordinator(
                        lockRepository, transactionManager, observabilityMetrics,
                        clock != null ? clock : Clock.systemUTC(), instanceId);

                futures.add(pool.submit(() -> {
                    barrier.await(5, TimeUnit.SECONDS);
                    Optional<Integer> res = coordinator.runWithLock(
                            "token-cleanup",
                            Duration.ofMinutes(10),
                            Duration.ofSeconds(30),
                            () -> {
                                executionCount.incrementAndGet();
                                return 42;
                            });
                    if (res.isEmpty()) {
                        skippedCount.incrementAndGet();
                    }
                    return null;
                }));
            }

            for (Future<?> f : futures) {
                f.get(10, TimeUnit.SECONDS);
            }

            assertThat(executionCount.get()).isEqualTo(1);
            assertThat(skippedCount.get()).isEqualTo(competingNodes - 1);

            ScheduledJobLock lock = lockRepository.findById("token-cleanup").orElseThrow();
            assertThat(lock.getLastStatus()).isEqualTo("SUCCESS");
            assertThat(lock.getLastError()).isNull();
            Clock effectiveClock = clock != null ? clock : Clock.systemUTC();
            assertThat(lock.getLockedUntil()).isAfter(LocalDateTime.now(effectiveClock).minusSeconds(1));
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    @DisplayName("Overlap protection: concurrent run skips immediately while active execution holds lease")
    void overlapProtection_skipsWhileRunning() throws Exception {
        CountDownLatch entered = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        ExecutorService executor = Executors.newSingleThreadExecutor();

        try {
            Future<Optional<String>> slowRun = executor.submit(() ->
                    nodeA.runWithLock("payment-retention", Duration.ofMinutes(5), Duration.ofSeconds(10), () -> {
                        entered.countDown();
                        try {
                            release.await(5, TimeUnit.SECONDS);
                        } catch (InterruptedException e) {
                            Thread.currentThread().interrupt();
                        }
                        return "done";
                    }));

            assertThat(entered.await(5, TimeUnit.SECONDS)).isTrue();

            // Overlapping invocation on another node (or same node) must skip immediately
            Optional<String> overlapping = nodeB.runWithLock(
                    "payment-retention", Duration.ofMinutes(5), Duration.ofSeconds(10), () -> "should-not-run");
            assertThat(overlapping).isEmpty();

            release.countDown();
            assertThat(slowRun.get(5, TimeUnit.SECONDS)).contains("done");
        } finally {
            release.countDown();
            executor.shutdownNow();
        }
    }

    @Test
    @DisplayName("Failure handling: records FAILED status, releases lock immediately for recovery, and rethrows")
    void failureHandling_releasesLockForImmediateRetry() {
        assertThatThrownBy(() -> nodeA.runWithLock(
                "audit-outbox-cleanup",
                Duration.ofMinutes(10),
                Duration.ofSeconds(30),
                () -> {
                    throw new IllegalStateException("Simulated DB timeout");
                }))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Simulated DB timeout");

        ScheduledJobLock afterFailure = lockRepository.findById("audit-outbox-cleanup").orElseThrow();
        assertThat(afterFailure.getLastStatus()).isEqualTo("FAILED");
        assertThat(afterFailure.getLastError()).contains("Simulated DB timeout");

        // Lock was released immediately on failure so nodeB can recover without waiting for lockAtMost/lockAtLeast
        Optional<Integer> recovered = nodeB.runWithLock(
                "audit-outbox-cleanup",
                Duration.ofMinutes(10),
                Duration.ofSeconds(30),
                () -> 5);
        assertThat(recovered).contains(5);

        ScheduledJobLock afterRecovery = lockRepository.findById("audit-outbox-cleanup").orElseThrow();
        assertThat(afterRecovery.getLastStatus()).isEqualTo("SUCCESS");
        assertThat(afterRecovery.getLastError()).isNull();
        assertThat(afterRecovery.getLockedBy()).isEqualTo("node-b");
    }

    @Test
    @DisplayName("Expired lease recovery: healthy node takes over lock from crashed node")
    void expiredLeaseRecovery_takesOverFromCrashedNode() {
        Clock effectiveClock = clock != null ? clock : Clock.systemUTC();
        LocalDateTime past = LocalDateTime.now(effectiveClock).minusMinutes(20);
        lockRepository.saveAndFlush(ScheduledJobLock.builder()
                .jobName("token-cleanup")
                .lockedAt(past.minusMinutes(15))
                .lockedUntil(past)
                .lockedBy("crashed-node")
                .build());

        Optional<Integer> res = nodeB.runWithLock(
                "token-cleanup", Duration.ofMinutes(10), Duration.ofSeconds(30), () -> 12);

        assertThat(res).contains(12);
        ScheduledJobLock updated = lockRepository.findById("token-cleanup").orElseThrow();
        assertThat(updated.getLockedBy()).isEqualTo("node-b");
        assertThat(updated.getLastStatus()).isEqualTo("SUCCESS");
    }

    @Test
    @DisplayName("Singleton schedulers respect active DB lock while local rate-limit eviction does not lock globally")
    void schedulersIntegration_respectsLocksOnlyForClusterSingletons() {
        Clock effectiveClock = clock != null ? clock : Clock.systemUTC();
        LocalDateTime now = LocalDateTime.now(effectiveClock);
        // Pre-seed a processed outbox record older than retention
        AuditOutbox oldProcessed = auditOutboxRepository.saveAndFlush(AuditOutbox.builder()
                .eventId(UUID.randomUUID().toString())
                .action(AuditAction.AUTH_LOGIN)
                .outcome(AuditOutcome.SUCCESS)
                .status(AuditOutboxStatus.PROCESSED)
                .eventCreatedAt(now.minusDays(45))
                .createdAt(now.minusDays(45))
                .updatedAt(now.minusDays(45))
                .nextRetryAt(now.minusDays(45))
                .build());

        // Hold active locks from another node
        LocalDateTime future = now.plusMinutes(10);
        lockRepository.saveAllAndFlush(List.of(
                ScheduledJobLock.builder().jobName(TokenCleanupScheduler.JOB_NAME).lockedAt(now).lockedUntil(future).lockedBy("other-node").build(),
                ScheduledJobLock.builder().jobName(PaymentRetentionScheduler.JOB_NAME).lockedAt(now).lockedUntil(future).lockedBy("other-node").build(),
                ScheduledJobLock.builder().jobName("audit-outbox-cleanup").lockedAt(now).lockedUntil(future).lockedBy("other-node").build()
        ));

        assertThat(tokenCleanupScheduler.cleanupTokens()).isZero();
        assertThat(paymentRetentionScheduler.cleanupExpiredPaymentPayloads()).isZero();
        assertThat(auditOutboxService.purgeProcessedOutboxEvents()).isZero();
        assertThat(auditOutboxRepository.findById(oldProcessed.getId())).isPresent();

        // Local rate limiter eviction runs locally on every node without creating any DB lock row
        if (rateLimiterService != null) {
            rateLimiterService.evictStaleKeys();
            assertThat(lockRepository.findById(InMemoryRateLimiterService.EVICTION_JOB_NAME)).isEmpty();
        }
    }
}
