package com.japaneselearning.common.audit;

import com.japaneselearning.common.observability.ObservabilityMetrics;
import com.japaneselearning.common.scheduling.ScheduledJobCoordinator;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Manages durable fallback persistence and horizontally scalable retry recovery for failed audit events.
 * <p>
 * Uses an atomic DB lease ({@code claimed_by}, {@code lease_expires_at}) so multiple backend instances
 * cannot recover the same outbox item concurrently, and enforces idempotent recovery using the durable
 * {@code event_id} unique constraint on {@code audit_logs} while preserving append-only semantics.
 */
@Service
@Slf4j
public class AuditOutboxService {

    static final int DEFAULT_BATCH_SIZE = 50;
    static final int DEFAULT_MAX_RETRIES = 5;
    static final long DEFAULT_LEASE_SECONDS = 60L;
    private static final long BASE_BACKOFF_SECONDS = 5L;
    private static final long MAX_BACKOFF_SECONDS = 300L;
    private static final int PROCESSED_RETENTION_DAYS = 30;

    private final AuditOutboxRepository outboxRepository;
    private final AuditLogRepository auditLogRepository;
    private final ObservabilityMetrics metrics;
    private final Clock clock;
    private final TransactionTemplate requiresNewTxTemplate;
    private final String instanceId;
    private ScheduledJobCoordinator jobCoordinator;

    @Autowired(required = false)
    public void setJobCoordinator(ScheduledJobCoordinator jobCoordinator) {
        this.jobCoordinator = jobCoordinator;
    }

    @Autowired
    public AuditOutboxService(
            AuditOutboxRepository outboxRepository,
            AuditLogRepository auditLogRepository,
            ObservabilityMetrics metrics,
            MeterRegistry meterRegistry,
            Clock clock,
            PlatformTransactionManager transactionManager) {
        this(outboxRepository, auditLogRepository, metrics, meterRegistry, clock, transactionManager,
                "audit-worker-" + UUID.randomUUID());
    }

    public AuditOutboxService(
            AuditOutboxRepository outboxRepository,
            AuditLogRepository auditLogRepository,
            ObservabilityMetrics metrics,
            MeterRegistry meterRegistry,
            Clock clock) {
        this(outboxRepository, auditLogRepository, metrics, meterRegistry, clock, null,
                "audit-worker-" + UUID.randomUUID());
    }

    public AuditOutboxService(
            AuditOutboxRepository outboxRepository,
            AuditLogRepository auditLogRepository,
            ObservabilityMetrics metrics,
            Clock clock) {
        this(outboxRepository, auditLogRepository, metrics, null, clock, null,
                "audit-worker-" + UUID.randomUUID());
    }

    public AuditOutboxService(
            AuditOutboxRepository outboxRepository,
            AuditLogRepository auditLogRepository,
            ObservabilityMetrics metrics,
            MeterRegistry meterRegistry,
            Clock clock,
            PlatformTransactionManager transactionManager,
            String instanceId) {
        this.outboxRepository = outboxRepository;
        this.auditLogRepository = auditLogRepository;
        this.metrics = metrics;
        this.clock = clock != null ? clock : Clock.systemUTC();
        this.instanceId = (instanceId != null && !instanceId.isBlank())
                ? instanceId
                : "audit-worker-" + UUID.randomUUID();

        if (transactionManager != null) {
            TransactionTemplate template = new TransactionTemplate(transactionManager);
            template.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
            this.requiresNewTxTemplate = template;
        } else {
            this.requiresNewTxTemplate = null;
        }

        if (meterRegistry != null) {
            Gauge.builder("app.audit.outbox.size", outboxRepository,
                            repo -> repo.countByStatus(AuditOutboxStatus.PENDING))
                    .description("Current number of PENDING audit outbox records")
                    .tag("status", "pending")
                    .register(meterRegistry);

            Gauge.builder("app.audit.outbox.size", outboxRepository,
                            repo -> repo.countByStatus(AuditOutboxStatus.DEAD_LETTER))
                    .description("Current number of DEAD_LETTER audit outbox records")
                    .tag("status", "dead_letter")
                    .register(meterRegistry);
        }
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public AuditOutbox enqueue(AuditLog failedLog, Throwable cause) {
        LocalDateTime now = LocalDateTime.now(clock);
        boolean critical = failedLog.getAction() != null && failedLog.getAction().isCritical();
        String durableEventId = (failedLog.getEventId() != null && !failedLog.getEventId().isBlank())
                ? failedLog.getEventId()
                : UUID.randomUUID().toString();

        AuditOutbox outbox = AuditOutbox.builder()
                .eventId(durableEventId)
                .actorId(failedLog.getActorId())
                .actorEmail(failedLog.getActorEmail())
                .actorRole(failedLog.getActorRole())
                .action(failedLog.getAction())
                .critical(critical)
                .targetType(failedLog.getTargetType())
                .targetId(failedLog.getTargetId())
                .outcome(failedLog.getOutcome() != null ? failedLog.getOutcome() : AuditOutcome.SUCCESS)
                .errorMessage(failedLog.getErrorMessage())
                .correlationId(failedLog.getCorrelationId())
                .clientIp(failedLog.getClientIp())
                .userAgent(failedLog.getUserAgent())
                .metadata(failedLog.getMetadata())
                .status(AuditOutboxStatus.PENDING)
                .retryCount(0)
                .maxRetries(DEFAULT_MAX_RETRIES)
                .nextRetryAt(now.plusSeconds(BASE_BACKOFF_SECONDS))
                .lastError(truncate(cause != null ? cause.getMessage() : "Unknown error", 500))
                .eventCreatedAt(failedLog.getCreatedAt() != null ? failedLog.getCreatedAt() : now)
                .createdAt(now)
                .updatedAt(now)
                .build();

        AuditOutbox saved = outboxRepository.save(outbox);
        if (metrics != null) {
            metrics.recordAuditOutboxEnqueued(critical);
        }
        log.warn("Enqueued failed audit event [outboxId={}, eventId={}, action={}, critical={}, correlationId={}]",
                saved.getId(), saved.getEventId(), saved.getAction(), critical, saved.getCorrelationId());
        return saved;
    }

    @Scheduled(fixedDelayString = "${app.audit.outbox.poll-interval-ms:5000}")
    public void processPendingOutboxEvents() {
        if (jobCoordinator == null) {
            doProcessPendingOutboxEvents();
            return;
        }
        jobCoordinator.recordLocalExecution("audit-outbox-poll", this::doProcessPendingOutboxEvents);
    }

    private void doProcessPendingOutboxEvents() {
        LocalDateTime now = LocalDateTime.now(clock);
        List<Long> candidateIds = outboxRepository.findClaimableOutboxIds(
                AuditOutboxStatus.PENDING, now, PageRequest.of(0, DEFAULT_BATCH_SIZE));

        for (Long outboxId : candidateIds) {
            boolean claimed = executeInRequiresNew(() -> tryClaimOutboxItem(outboxId, now));
            if (claimed) {
                executeInRequiresNew(() -> {
                    recoverClaimedItem(outboxId);
                    return null;
                });
            }
        }
    }

    boolean tryClaimOutboxItem(Long outboxId, LocalDateTime now) {
        LocalDateTime leaseExpiresAt = now.plusSeconds(DEFAULT_LEASE_SECONDS);
        int updated = outboxRepository.claimOutboxItem(
                outboxId, AuditOutboxStatus.PENDING, instanceId, now, leaseExpiresAt);
        return updated == 1;
    }

    void recoverClaimedItem(Long outboxId) {
        AuditOutbox item = outboxRepository.findById(outboxId).orElse(null);
        if (item == null || item.getStatus() != AuditOutboxStatus.PENDING || !instanceId.equals(item.getClaimedBy())) {
            return;
        }

        LocalDateTime now = LocalDateTime.now(clock);
        if (auditLogRepository.existsByEventId(item.getEventId())) {
            markProcessed(item, now);
            return;
        }

        try {
            AuditLog auditLog = AuditLog.builder()
                    .eventId(item.getEventId())
                    .actorId(item.getActorId())
                    .actorEmail(item.getActorEmail())
                    .actorRole(item.getActorRole())
                    .action(item.getAction())
                    .targetType(item.getTargetType())
                    .targetId(item.getTargetId())
                    .outcome(item.getOutcome())
                    .errorMessage(item.getErrorMessage())
                    .correlationId(item.getCorrelationId())
                    .clientIp(item.getClientIp())
                    .userAgent(item.getUserAgent())
                    .metadata(item.getMetadata())
                    .createdAt(item.getEventCreatedAt())
                    .build();

            auditLogRepository.saveAndFlush(auditLog);
            markProcessed(item, now);

            if (metrics != null) {
                metrics.recordAuditOutboxRecovered();
            }
            log.info("Recovered audit outbox item [outboxId={}, auditLogId={}, eventId={}, action={}, instanceId={}]",
                    item.getId(), auditLog.getId(), item.getEventId(), item.getAction(), instanceId);
        } catch (DataIntegrityViolationException dive) {
            if (auditLogRepository.existsByEventId(item.getEventId())) {
                log.info("Idempotent recovery hit for duplicate eventId={} [outboxId={}, instanceId={}]",
                        item.getEventId(), item.getId(), instanceId);
                markProcessed(item, now);
                return;
            }
            handleRetryOrDeadLetter(item, now, dive);
        } catch (Exception ex) {
            handleRetryOrDeadLetter(item, now, ex);
        }
    }

    private void markProcessed(AuditOutbox item, LocalDateTime now) {
        item.setStatus(AuditOutboxStatus.PROCESSED);
        item.setLastError(null);
        item.setClaimedBy(null);
        item.setClaimedAt(null);
        item.setLeaseExpiresAt(null);
        item.setUpdatedAt(now);
        outboxRepository.save(item);
    }

    private void handleRetryOrDeadLetter(AuditOutbox item, LocalDateTime now, Exception ex) {
        int nextRetry = item.getRetryCount() + 1;
        item.setRetryCount(nextRetry);
        item.setLastError(truncate(ex.getMessage(), 500));
        item.setClaimedBy(null);
        item.setClaimedAt(null);
        item.setLeaseExpiresAt(null);
        item.setUpdatedAt(now);

        if (nextRetry >= item.getMaxRetries()) {
            item.setStatus(AuditOutboxStatus.DEAD_LETTER);
            if (metrics != null) {
                metrics.recordAuditOutboxDeadLetter();
            }
            log.error("Audit outbox item moved to DEAD_LETTER after {} retries [outboxId={}, eventId={}, action={}, critical={}]: {}",
                    nextRetry, item.getId(), item.getEventId(), item.getAction(), item.isCritical(), ex.getMessage());
        } else {
            long backoffSeconds = Math.min(BASE_BACKOFF_SECONDS * (1L << Math.min(nextRetry - 1, 10)), MAX_BACKOFF_SECONDS);
            item.setNextRetryAt(now.plusSeconds(backoffSeconds));
            if (metrics != null) {
                metrics.recordAuditOutboxRetry();
            }
            log.warn("Audit outbox retry #{} scheduled in {}s [outboxId={}, eventId={}, action={}]: {}",
                    nextRetry, backoffSeconds, item.getId(), item.getEventId(), item.getAction(), ex.getMessage());
        }
        outboxRepository.save(item);
    }

    private <T> T executeInRequiresNew(Supplier<T> action) {
        if (requiresNewTxTemplate != null) {
            return requiresNewTxTemplate.execute(status -> action.get());
        }
        return action.get();
    }

    @Scheduled(cron = "${app.audit.outbox.cleanup-cron:0 30 3 * * ?}")
    public int purgeProcessedOutboxEvents() {
        if (jobCoordinator == null) {
            return doPurgeProcessedOutboxEvents();
        }
        return jobCoordinator.runWithLock(
                        "audit-outbox-cleanup",
                        Duration.ofMinutes(15),
                        Duration.ofSeconds(30),
                        this::doPurgeProcessedOutboxEvents)
                .orElse(0);
    }

    private int doPurgeProcessedOutboxEvents() {
        LocalDateTime cutoff = LocalDateTime.now(clock).minusDays(PROCESSED_RETENTION_DAYS);
        Integer deleted = executeInRequiresNew(
                () -> outboxRepository.deleteProcessedOlderThan(AuditOutboxStatus.PROCESSED, cutoff));
        return deleted != null ? deleted : 0;
    }

    private static String truncate(String value, int maxLen) {
        if (value == null) {
            return null;
        }
        return value.length() > maxLen ? value.substring(0, maxLen) : value;
    }
}
