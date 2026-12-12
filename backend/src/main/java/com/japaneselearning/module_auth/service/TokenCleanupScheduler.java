package com.japaneselearning.module_auth.service;

import com.japaneselearning.common.observability.ObservabilityMetrics;
import com.japaneselearning.common.scheduling.ScheduledJobCoordinator;
import com.japaneselearning.module_auth.repository.RefreshTokenRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

@Service
@Slf4j
public class TokenCleanupScheduler {

    public static final String JOB_NAME = "token-cleanup";
    private static final Duration LOCK_AT_MOST = Duration.ofMinutes(15);
    private static final Duration LOCK_AT_LEAST = Duration.ofSeconds(30);
    private static final int DEFAULT_BATCH_SIZE = 500;
    private static final int MAX_BATCH_SIZE = 5000;
    private static final int DEFAULT_MAX_BATCHES = 100;

    private final RefreshTokenRepository refreshTokenRepository;
    private final Clock clock;
    private final ScheduledJobCoordinator jobCoordinator;
    private final TransactionTemplate requiresNewTxTemplate;
    private final ObservabilityMetrics observabilityMetrics;

    @Value("${app.jwt.token-cleanup-batch-size:500}")
    private int batchSize = DEFAULT_BATCH_SIZE;

    @Value("${app.jwt.token-cleanup-max-batches:100}")
    private int maxBatches = DEFAULT_MAX_BATCHES;

    public TokenCleanupScheduler(RefreshTokenRepository refreshTokenRepository) {
        this(refreshTokenRepository, Clock.systemUTC(), null, null, null);
    }

    public TokenCleanupScheduler(RefreshTokenRepository refreshTokenRepository, Clock clock) {
        this(refreshTokenRepository, clock, null, null, null);
    }

    public TokenCleanupScheduler(
            RefreshTokenRepository refreshTokenRepository,
            Clock clock,
            ScheduledJobCoordinator jobCoordinator,
            PlatformTransactionManager transactionManager) {
        this(refreshTokenRepository, clock, jobCoordinator, transactionManager, null);
    }

    @Autowired
    public TokenCleanupScheduler(
            RefreshTokenRepository refreshTokenRepository,
            Clock clock,
            @Autowired(required = false) ScheduledJobCoordinator jobCoordinator,
            @Autowired(required = false) PlatformTransactionManager transactionManager,
            @Autowired(required = false) ObservabilityMetrics observabilityMetrics) {
        this.refreshTokenRepository = refreshTokenRepository;
        this.clock = clock != null ? clock : Clock.systemUTC();
        this.jobCoordinator = jobCoordinator;
        this.requiresNewTxTemplate = createRequiresNewTemplate(transactionManager);
        this.observabilityMetrics = observabilityMetrics;
    }

    private static TransactionTemplate createRequiresNewTemplate(PlatformTransactionManager transactionManager) {
        if (transactionManager == null) {
            return null;
        }
        TransactionTemplate template = new TransactionTemplate(transactionManager);
        template.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        return template;
    }

    /**
     * Run daily at 2:00 AM (or per configured cron) to clean up expired and revoked refresh tokens
     * in bounded database batches under a cluster-wide lease lock.
     */
    @Scheduled(cron = "${app.jwt.token-cleanup-cron:0 0 2 * * ?}")
    public int cleanupTokens() {
        if (jobCoordinator == null) {
            return cleanupExpiredOrRevokedTokens();
        }
        return jobCoordinator.runWithLock(JOB_NAME, LOCK_AT_MOST, LOCK_AT_LEAST, this::cleanupExpiredOrRevokedTokens)
                .orElse(0);
    }

    /**
     * Bounded, repeatable, and resumable cleanup of expired or revoked refresh tokens.
     * Each batch runs in its own {@code PROPAGATION_REQUIRES_NEW} transaction so completed batches
     * commit independently without holding long-lived row locks.
     * Guaranteed not to delete or affect active sessions (where revoked = false AND expiredAt >= now).
     *
     * @return the total number of deleted records across all executed batches
     */
    public int cleanupExpiredOrRevokedTokens() {
        return cleanupExpiredOrRevokedTokens(batchSize, maxBatches);
    }

    /**
     * Executes bounded batch cleanup with explicit batch size and max batch count bounds.
     *
     * @param requestedBatchSize number of rows per batch (clamped to [1, 5000])
     * @param requestedMaxBatches maximum batches per run (clamped to >= 1)
     * @return total number of deleted records
     */
    public int cleanupExpiredOrRevokedTokens(int requestedBatchSize, int requestedMaxBatches) {
        int effectiveBatchSize = Math.max(1, Math.min(requestedBatchSize, MAX_BATCH_SIZE));
        int effectiveMaxBatches = Math.max(1, requestedMaxBatches);
        LocalDateTime now = LocalDateTime.now(clock);
        long startNanos = System.nanoTime();

        log.info("Starting bounded cleanup of expired or revoked refresh tokens (batchSize={}, maxBatches={})...",
                effectiveBatchSize, effectiveMaxBatches);

        int totalDeleted = 0;
        int batchesExecuted = 0;
        boolean hitBatchLimit = false;

        try {
            // Phase 1: Expired tokens (indexed scan on idx_refresh_tokens_expired_at)
            while (batchesExecuted < effectiveMaxBatches) {
                BatchResult result = executeBatchInRequiresNew(() -> {
                    List<Long> ids = refreshTokenRepository.findExpiredTokenIds(
                            now, PageRequest.of(0, effectiveBatchSize));
                    if (ids.isEmpty()) {
                        return BatchResult.EMPTY;
                    }
                    int deleted = refreshTokenRepository.deleteBatchByIdsIfEligible(ids, now);
                    return new BatchResult(ids.size(), deleted);
                });

                if (result.fetched() == 0) {
                    break;
                }

                totalDeleted += result.deleted();
                batchesExecuted++;
                recordBatchMetric("expired", result.deleted());

                if (result.fetched() < effectiveBatchSize) {
                    break;
                }
                if (batchesExecuted >= effectiveMaxBatches) {
                    hitBatchLimit = true;
                    break;
                }
            }

            // Phase 2: Revoked tokens (indexed scan on idx_refresh_tokens_revoked)
            while (batchesExecuted < effectiveMaxBatches) {
                BatchResult result = executeBatchInRequiresNew(() -> {
                    List<Long> ids = refreshTokenRepository.findRevokedTokenIds(
                            PageRequest.of(0, effectiveBatchSize));
                    if (ids.isEmpty()) {
                        return BatchResult.EMPTY;
                    }
                    int deleted = refreshTokenRepository.deleteBatchByIdsIfEligible(ids, now);
                    return new BatchResult(ids.size(), deleted);
                });

                if (result.fetched() == 0) {
                    break;
                }

                totalDeleted += result.deleted();
                batchesExecuted++;
                recordBatchMetric("revoked", result.deleted());

                if (result.fetched() < effectiveBatchSize) {
                    break;
                }
                if (batchesExecuted >= effectiveMaxBatches) {
                    hitBatchLimit = true;
                    break;
                }
            }

            String outcome = hitBatchLimit ? "partial" : "success";
            recordRunDuration(outcome, startNanos);

            if (hitBatchLimit) {
                log.info("Paused bounded refresh token cleanup after reaching maxBatches={} (deleted {} token(s) across {} batch(es)); remaining tokens will resume on next run.",
                        effectiveMaxBatches, totalDeleted, batchesExecuted);
            } else {
                log.info("Successfully cleaned up {} expired or revoked refresh token(s) across {} batch(es).",
                        totalDeleted, batchesExecuted);
            }
            return totalDeleted;
        } catch (RuntimeException | Error ex) {
            recordRunDuration("failure", startNanos);
            log.warn("Refresh token cleanup interrupted after deleting {} token(s) across {} batch(es): {}",
                    totalDeleted, batchesExecuted, ex.getMessage());
            throw ex;
        }
    }

    private <T> T executeBatchInRequiresNew(Supplier<T> action) {
        if (requiresNewTxTemplate != null) {
            return requiresNewTxTemplate.execute(status -> action.get());
        }
        return action.get();
    }

    private void recordBatchMetric(String reason, int deletedCount) {
        if (observabilityMetrics != null) {
            observabilityMetrics.recordTokenCleanupBatch(reason, deletedCount);
        }
    }

    private void recordRunDuration(String outcome, long startNanos) {
        if (observabilityMetrics != null) {
            long durationMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNanos);
            observabilityMetrics.recordTokenCleanupRun(outcome, durationMs);
        }
    }

    private record BatchResult(int fetched, int deleted) {
        private static final BatchResult EMPTY = new BatchResult(0, 0);
    }
}
