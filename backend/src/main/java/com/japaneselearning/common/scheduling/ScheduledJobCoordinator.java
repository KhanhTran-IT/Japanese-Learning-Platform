package com.japaneselearning.common.scheduling;

import com.japaneselearning.common.observability.ObservabilityMetrics;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

/**
 * Coordinates cluster-wide singleton scheduled jobs using database-backed lease locks
 * ({@code scheduled_job_locks}) and records low-cardinality execution metrics.
 * <p>
 * Lock acquisition and completion run in {@code PROPAGATION_REQUIRES_NEW} transactions so
 * row locks on {@code scheduled_job_locks} are never held while the target job executes.
 */
@Service
@Slf4j
public class ScheduledJobCoordinator {

    private static final String STATUS_SUCCESS = "SUCCESS";
    private static final String STATUS_FAILED = "FAILED";

    private final ScheduledJobLockRepository lockRepository;
    private final TransactionTemplate requiresNewTxTemplate;
    private final ObservabilityMetrics metrics;
    private final Clock clock;
    private final String instanceId;

    @Autowired
    public ScheduledJobCoordinator(
            ScheduledJobLockRepository lockRepository,
            PlatformTransactionManager transactionManager,
            ObservabilityMetrics metrics,
            Clock clock) {
        this(lockRepository, transactionManager, metrics, clock,
                "scheduler-" + UUID.randomUUID());
    }

    public ScheduledJobCoordinator(
            ScheduledJobLockRepository lockRepository,
            PlatformTransactionManager transactionManager,
            ObservabilityMetrics metrics,
            Clock clock,
            String instanceId) {
        this.lockRepository = lockRepository;
        TransactionTemplate template = new TransactionTemplate(transactionManager);
        template.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        this.requiresNewTxTemplate = template;
        this.metrics = metrics;
        this.clock = clock != null ? clock : Clock.systemUTC();
        this.instanceId = (instanceId != null && !instanceId.isBlank())
                ? instanceId
                : "scheduler-" + UUID.randomUUID();
    }

    public String getInstanceId() {
        return instanceId;
    }

    /**
     * Attempts to acquire a cluster-wide DB lease lock for {@code jobName}.
     * If acquired, executes {@code action} outside the lock transaction, then updates
     * the lease to {@code max(completedAt, startedAt + lockAtLeast)} on success or
     * releases immediately on failure.
     *
     * @return {@link Optional#empty()} if another instance holds an active lease;
     *         otherwise {@link Optional} containing the action result.
     */
    public <T> Optional<T> runWithLock(
            String jobName,
            Duration lockAtMost,
            Duration lockAtLeast,
            Supplier<T> action) {
        LocalDateTime startedAt = LocalDateTime.now(clock);
        LocalDateTime lockUntil = startedAt.plus(lockAtMost);

        if (!tryAcquire(jobName, startedAt, lockUntil)) {
            if (metrics != null) {
                metrics.recordScheduledJobExecution(jobName, "skipped_lock_held", 0L);
            }
            log.debug("Skipping scheduled job '{}' — active lock held by another instance [instanceId={}]",
                    jobName, instanceId);
            return Optional.empty();
        }

        long startNanos = System.nanoTime();
        try {
            T result = action.get();
            LocalDateTime completedAt = LocalDateTime.now(clock);
            LocalDateTime minLockUntil = startedAt.plus(lockAtLeast);
            LocalDateTime releaseUntil = minLockUntil.isAfter(completedAt) ? minLockUntil : completedAt;

            completeQuietly(jobName, releaseUntil, completedAt, STATUS_SUCCESS, null);
            if (metrics != null) {
                metrics.recordScheduledJobExecution(
                        jobName, "success", TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNanos));
            }
            return Optional.ofNullable(result);
        } catch (RuntimeException | Error ex) {
            LocalDateTime failedAt = LocalDateTime.now(clock);
            completeQuietly(jobName, failedAt, failedAt, STATUS_FAILED, truncate(ex.getMessage(), 500));
            if (metrics != null) {
                metrics.recordScheduledJobExecution(
                        jobName, "failure", TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNanos));
            }
            throw ex;
        }
    }

    /**
     * Executes a non-singleton scheduled job (local JVM or per-row leased) and records
     * low-cardinality duration and outcome metrics without acquiring a global DB lock.
     */
    public <T> T recordLocalExecution(String jobName, Supplier<T> action) {
        long startNanos = System.nanoTime();
        try {
            T result = action.get();
            if (metrics != null) {
                metrics.recordScheduledJobExecution(
                        jobName, "success", TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNanos));
            }
            return result;
        } catch (RuntimeException | Error ex) {
            if (metrics != null) {
                metrics.recordScheduledJobExecution(
                        jobName, "failure", TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNanos));
            }
            throw ex;
        }
    }

    public void recordLocalExecution(String jobName, Runnable action) {
        recordLocalExecution(jobName, () -> {
            action.run();
            return null;
        });
    }

    private boolean tryAcquire(String jobName, LocalDateTime now, LocalDateTime lockUntil) {
        Boolean updated = requiresNewTxTemplate.execute(status ->
                lockRepository.tryAcquireLock(jobName, instanceId, now, lockUntil) == 1);
        if (Boolean.TRUE.equals(updated)) {
            return true;
        }

        // Row might not exist yet; attempt initial insert in its own REQUIRES_NEW tx.
        try {
            Boolean inserted = requiresNewTxTemplate.execute(status -> {
                if (lockRepository.existsById(jobName)) {
                    return false;
                }
                ScheduledJobLock lock = ScheduledJobLock.builder()
                        .jobName(jobName)
                        .lockedAt(now)
                        .lockedUntil(lockUntil)
                        .lockedBy(instanceId)
                        .build();
                lockRepository.saveAndFlush(lock);
                return true;
            });
            return Boolean.TRUE.equals(inserted);
        } catch (DataIntegrityViolationException raceOnInsert) {
            log.debug("Lost initial lock insert race for job '{}' [instanceId={}]", jobName, instanceId);
            return false;
        }
    }

    private void completeQuietly(
            String jobName,
            LocalDateTime lockedUntil,
            LocalDateTime completedAt,
            String status,
            String error) {
        try {
            requiresNewTxTemplate.execute(txStatus -> {
                lockRepository.completeLock(jobName, instanceId, lockedUntil, completedAt, status, error);
                return null;
            });
        } catch (Exception ex) {
            log.warn("Failed to update scheduled_job_locks completion state for job '{}' [status={}]: {}",
                    jobName, status, ex.getMessage());
        }
    }

    private static String truncate(String value, int maxLen) {
        if (value == null) {
            return null;
        }
        return value.length() > maxLen ? value.substring(0, maxLen) : value;
    }
}
