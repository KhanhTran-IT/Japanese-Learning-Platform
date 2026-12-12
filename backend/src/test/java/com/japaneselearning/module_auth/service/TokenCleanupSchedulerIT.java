package com.japaneselearning.module_auth.service;

import com.japaneselearning.common.observability.ObservabilityMetrics;
import com.japaneselearning.common.scheduling.ScheduledJobCoordinator;
import com.japaneselearning.common.scheduling.ScheduledJobLock;
import com.japaneselearning.common.scheduling.ScheduledJobLockRepository;
import com.japaneselearning.module_auth.entity.RefreshToken;
import com.japaneselearning.module_auth.repository.RefreshTokenRepository;
import com.japaneselearning.module_user.entity.User;
import com.japaneselearning.module_user.enums.UserStatus;
import com.japaneselearning.module_user.repository.UserRepository;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.data.domain.Pageable;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
class TokenCleanupSchedulerIT {

    @Autowired
    private TokenCleanupScheduler tokenCleanupScheduler;

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ScheduledJobLockRepository scheduledJobLockRepository;

    @Autowired
    private ScheduledJobCoordinator scheduledJobCoordinator;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Autowired
    private ObservabilityMetrics observabilityMetrics;

    @Autowired
    private MeterRegistry meterRegistry;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private Clock clock;

    private User testUser;

    @BeforeEach
    void setUp() {
        refreshTokenRepository.deleteAll();
        scheduledJobLockRepository.deleteAll();
        testUser = userRepository.findByEmail("token-cleanup-it@example.com")
                .orElseGet(() -> userRepository.save(User.builder()
                        .email("token-cleanup-it@example.com")
                        .fullName("Token Cleanup IT User")
                        .passwordHash("encoded-hash")
                        .status(UserStatus.ACTIVE)
                        .build()));
    }

    @Test
    @DisplayName("Large dataset: deletes expired and revoked tokens in bounded batches while preserving active tokens and recording metrics")
    void largeDataset_deletesExpiredAndRevokedInBatches_preservesActiveTokensAndRecordsMetrics() {
        LocalDateTime now = LocalDateTime.now(clock);

        int expiredOnlyCount = 1200;
        int revokedOnlyCount = 800;
        int expiredAndRevokedCount = 300;
        int activeFalseCount = 200;
        int activeNullRevokedCount = 50;

        seedTokensBulk(expiredOnlyCount, now.minusDays(2), false);
        seedTokensBulk(revokedOnlyCount, now.plusDays(5), true);
        seedTokensBulk(expiredAndRevokedCount, now.minusHours(3), true);
        seedTokensBulk(activeFalseCount, now.plusDays(7), false);
        seedTokensBulk(activeNullRevokedCount, now.plusDays(7), null);

        double deletedBefore = totalDeletedMetric();
        long successTimerBefore = timerCount("success");

        int deleted = tokenCleanupScheduler.cleanupExpiredOrRevokedTokens(150, 50);

        int expectedDeleted = expiredOnlyCount + revokedOnlyCount + expiredAndRevokedCount;
        int expectedRemaining = activeFalseCount + activeNullRevokedCount;

        assertThat(deleted).isEqualTo(expectedDeleted);
        assertThat(refreshTokenRepository.count()).isEqualTo(expectedRemaining);

        List<RefreshToken> remaining = refreshTokenRepository.findAll();
        assertThat(remaining).hasSize(expectedRemaining);
        assertThat(remaining).allSatisfy(token -> {
            assertThat(token.getExpiredAt()).isAfterOrEqualTo(now.minusSeconds(1));
            assertThat(token.getRevoked()).isNotEqualTo(Boolean.TRUE);
        });

        assertThat(totalDeletedMetric() - deletedBefore).isEqualTo(expectedDeleted);
        assertThat(timerCount("success")).isGreaterThan(successTimerBefore);
        assertThat(batchMetric("expired")).isGreaterThan(1.0);
        assertThat(batchMetric("revoked")).isGreaterThan(1.0);
    }

    @Test
    @DisplayName("Interrupted cleanup via maxBatches cap: stops within budget and resumes safely on next iteration")
    void interruptedByMaxBatches_stopsWithinBudgetAndResumesSafely() {
        LocalDateTime now = LocalDateTime.now(clock);

        seedTokensBulk(500, now.minusDays(1), false);
        seedTokensBulk(300, now.plusDays(3), true);
        seedTokensBulk(100, now.plusDays(7), false);

        long partialTimerBefore = timerCount("partial");
        long successTimerBefore = timerCount("success");

        // Run 1: capped at 3 batches of 100 -> deletes 300 tokens and stops
        int firstRunDeleted = tokenCleanupScheduler.cleanupExpiredOrRevokedTokens(100, 3);
        assertThat(firstRunDeleted).isEqualTo(300);
        assertThat(refreshTokenRepository.count()).isEqualTo(600);
        assertThat(timerCount("partial")).isGreaterThan(partialTimerBefore);

        // Run 2: resumes and drains remaining 500 eligible tokens while keeping 100 active tokens
        int secondRunDeleted = tokenCleanupScheduler.cleanupExpiredOrRevokedTokens(100, 10);
        assertThat(secondRunDeleted).isEqualTo(500);
        assertThat(refreshTokenRepository.count()).isEqualTo(100);
        assertThat(timerCount("success")).isGreaterThan(successTimerBefore);
    }

    @Test
    @DisplayName("Interrupted cleanup via mid-run failure: committed batches persist, lock releases, and next run resumes")
    void interruptedByMidRunException_commitsCompletedBatches_releasesLock_andResumes() {
        LocalDateTime now = LocalDateTime.now(clock);

        seedTokensBulk(250, now.minusDays(1), false);
        seedTokensBulk(150, now.plusDays(3), true);
        seedTokensBulk(50, now.plusDays(7), false);

        AtomicInteger deleteCalls = new AtomicInteger(0);
        RefreshTokenRepository failingRepo = (RefreshTokenRepository) Proxy.newProxyInstance(
                RefreshTokenRepository.class.getClassLoader(),
                new Class<?>[]{RefreshTokenRepository.class},
                (proxy, method, args) -> {
                    if ("deleteBatchByIdsIfEligible".equals(method.getName())
                            && deleteCalls.incrementAndGet() == 2) {
                        throw new DataAccessResourceFailureException("Simulated transient DB failure on batch 2");
                    }
                    try {
                        return method.invoke(refreshTokenRepository, args);
                    } catch (InvocationTargetException ex) {
                        throw ex.getTargetException();
                    }
                });

        Clock fixedUtc = Clock.fixed(Instant.now(clock), ZoneOffset.UTC);
        TokenCleanupScheduler failingScheduler = new TokenCleanupScheduler(
                failingRepo,
                fixedUtc,
                scheduledJobCoordinator,
                transactionManager,
                observabilityMetrics
        );

        long failureTimerBefore = timerCount("failure");

        assertThatThrownBy(() -> failingScheduler.cleanupExpiredOrRevokedTokens(100, 10))
                .isInstanceOf(DataAccessResourceFailureException.class);

        // Batch 1 (100 rows) committed independently in REQUIRES_NEW before batch 2 failed
        assertThat(refreshTokenRepository.count()).isEqualTo(350);
        assertThat(timerCount("failure")).isGreaterThan(failureTimerBefore);

        // Now run coordinated cleanup: should acquire lock cleanly and finish remaining 300 eligible tokens
        int resumedDeleted = tokenCleanupScheduler.cleanupTokens();
        assertThat(resumedDeleted).isEqualTo(300);
        assertThat(refreshTokenRepository.count()).isEqualTo(50);

        ScheduledJobLock lock = scheduledJobLockRepository.findById(TokenCleanupScheduler.JOB_NAME).orElseThrow();
        assertThat(lock.getLastStatus()).isEqualTo("SUCCESS");
    }

    @Test
    @DisplayName("Multi-instance coordination: skips cleanup when another instance holds active lock")
    void multiInstanceLock_skipsWhenLockHeldByAnotherInstance() {
        LocalDateTime now = LocalDateTime.now(clock);
        seedTokensBulk(20, now.minusDays(1), false);

        scheduledJobLockRepository.saveAndFlush(ScheduledJobLock.builder()
                .jobName(TokenCleanupScheduler.JOB_NAME)
                .lockedAt(now)
                .lockedUntil(now.plusMinutes(10))
                .lockedBy("other-instance")
                .build());

        int deleted = tokenCleanupScheduler.cleanupTokens();

        assertThat(deleted).isZero();
        assertThat(refreshTokenRepository.count()).isEqualTo(20);
    }

    private void seedTokensBulk(int count, LocalDateTime expiredAt, Boolean revoked) {
        List<Object[]> batchArgs = new ArrayList<>(count);
        Timestamp expiredTs = Timestamp.valueOf(expiredAt);
        Timestamp createdTs = Timestamp.valueOf(expiredAt.minusDays(1));
        for (int i = 0; i < count; i++) {
            batchArgs.add(new Object[]{
                    testUser.getId(),
                    UUID.randomUUID().toString().replace("-", "") + UUID.randomUUID().toString().replace("-", ""),
                    expiredTs,
                    revoked,
                    createdTs
            });
        }
        jdbcTemplate.batchUpdate(
                "INSERT INTO refresh_tokens (user_id, token_hash, expired_at, revoked, created_at) VALUES (?, ?, ?, ?, ?)",
                batchArgs
        );
    }

    private double totalDeletedMetric() {
        return meterRegistry.find("app.auth.token.cleanup.deleted")
                .counters()
                .stream()
                .mapToDouble(Counter::count)
                .sum();
    }

    private double batchMetric(String reason) {
        Counter counter = meterRegistry.find("app.auth.token.cleanup.batches")
                .tag("reason", reason)
                .counter();
        return counter != null ? counter.count() : 0.0;
    }

    private long timerCount(String outcome) {
        Timer timer = meterRegistry.find("app.auth.token.cleanup.duration")
                .tag("outcome", outcome)
                .timer();
        return timer != null ? timer.count() : 0L;
    }
}
