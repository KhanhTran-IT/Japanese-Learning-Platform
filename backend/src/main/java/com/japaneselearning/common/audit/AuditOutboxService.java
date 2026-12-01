package com.japaneselearning.common.audit;

import com.japaneselearning.common.observability.ObservabilityMetrics;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Manages durable fallback persistence and scheduled retry recovery for failed audit events.
 * <p>
 * Preserves append-only semantics on {@code audit_logs}: recovered events are inserted into
 * {@code audit_logs} with their original {@code eventCreatedAt}, while {@code audit_outbox}
 * tracks operational retry state and dead-lettering.
 */
@Service
@Slf4j
public class AuditOutboxService {

    static final int DEFAULT_BATCH_SIZE = 50;
    static final int DEFAULT_MAX_RETRIES = 5;
    private static final long BASE_BACKOFF_SECONDS = 5L;
    private static final long MAX_BACKOFF_SECONDS = 300L;
    private static final int PROCESSED_RETENTION_DAYS = 30;

    private final AuditOutboxRepository outboxRepository;
    private final AuditLogRepository auditLogRepository;
    private final ObservabilityMetrics metrics;
    private final Clock clock;

    @Autowired
    public AuditOutboxService(
            AuditOutboxRepository outboxRepository,
            AuditLogRepository auditLogRepository,
            ObservabilityMetrics metrics,
            MeterRegistry meterRegistry,
            Clock clock) {
        this.outboxRepository = outboxRepository;
        this.auditLogRepository = auditLogRepository;
        this.metrics = metrics;
        this.clock = clock != null ? clock : Clock.systemUTC();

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

    public AuditOutboxService(
            AuditOutboxRepository outboxRepository,
            AuditLogRepository auditLogRepository,
            ObservabilityMetrics metrics,
            Clock clock) {
        this(outboxRepository, auditLogRepository, metrics, null, clock);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public AuditOutbox enqueue(AuditLog failedLog, Throwable cause) {
        LocalDateTime now = LocalDateTime.now(clock);
        boolean critical = failedLog.getAction() != null && failedLog.getAction().isCritical();

        AuditOutbox outbox = AuditOutbox.builder()
                .eventId(UUID.randomUUID().toString())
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
        log.warn("Enqueued failed audit event [outboxId={}, action={}, critical={}, correlationId={}]",
                saved.getId(), saved.getAction(), critical, saved.getCorrelationId());
        return saved;
    }

    @Scheduled(fixedDelayString = "${app.audit.outbox.poll-interval-ms:5000}")
    public void processPendingOutboxEvents() {
        LocalDateTime now = LocalDateTime.now(clock);
        List<AuditOutbox> dueEvents = outboxRepository.findDueOutboxEvents(
                AuditOutboxStatus.PENDING, now, PageRequest.of(0, DEFAULT_BATCH_SIZE));

        for (AuditOutbox item : dueEvents) {
            processSingleOutboxItem(item.getId());
        }
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void processSingleOutboxItem(Long outboxId) {
        AuditOutbox item = outboxRepository.findById(outboxId).orElse(null);
        if (item == null || item.getStatus() != AuditOutboxStatus.PENDING) {
            return;
        }

        LocalDateTime now = LocalDateTime.now(clock);
        try {
            AuditLog auditLog = AuditLog.builder()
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

            auditLogRepository.save(auditLog);
            item.setStatus(AuditOutboxStatus.PROCESSED);
            item.setUpdatedAt(now);
            item.setLastError(null);
            outboxRepository.save(item);

            if (metrics != null) {
                metrics.recordAuditOutboxRecovered();
            }
            log.info("Recovered audit outbox item [outboxId={}, auditLogId={}, action={}, correlationId={}]",
                    item.getId(), auditLog.getId(), item.getAction(), item.getCorrelationId());
        } catch (Exception ex) {
            int nextRetry = item.getRetryCount() + 1;
            item.setRetryCount(nextRetry);
            item.setLastError(truncate(ex.getMessage(), 500));
            item.setUpdatedAt(now);

            if (nextRetry >= item.getMaxRetries()) {
                item.setStatus(AuditOutboxStatus.DEAD_LETTER);
                if (metrics != null) {
                    metrics.recordAuditOutboxDeadLetter();
                }
                log.error("Audit outbox item moved to DEAD_LETTER after {} retries [outboxId={}, action={}, critical={}, correlationId={}]: {}",
                        nextRetry, item.getId(), item.getAction(), item.isCritical(), item.getCorrelationId(), ex.getMessage());
            } else {
                long backoffSeconds = Math.min(BASE_BACKOFF_SECONDS * (1L << Math.min(nextRetry - 1, 10)), MAX_BACKOFF_SECONDS);
                item.setNextRetryAt(now.plusSeconds(backoffSeconds));
                if (metrics != null) {
                    metrics.recordAuditOutboxRetry();
                }
                log.warn("Audit outbox retry #{} scheduled in {}s [outboxId={}, action={}]: {}",
                        nextRetry, backoffSeconds, item.getId(), item.getAction(), ex.getMessage());
            }
            outboxRepository.save(item);
        }
    }

    @Scheduled(cron = "${app.audit.outbox.cleanup-cron:0 30 3 * * ?}")
    @Transactional
    public int purgeProcessedOutboxEvents() {
        LocalDateTime cutoff = LocalDateTime.now(clock).minusDays(PROCESSED_RETENTION_DAYS);
        return outboxRepository.deleteProcessedOlderThan(AuditOutboxStatus.PROCESSED, cutoff);
    }

    private static String truncate(String value, int maxLen) {
        if (value == null) {
            return null;
        }
        return value.length() > maxLen ? value.substring(0, maxLen) : value;
    }
}
