package com.japaneselearning.common.audit;

import com.japaneselearning.common.observability.ObservabilityMetrics;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("AuditOutboxService Unit Tests")
class AuditOutboxServiceTest {

    @Mock
    private AuditOutboxRepository outboxRepository;

    @Mock
    private AuditLogRepository auditLogRepository;

    private SimpleMeterRegistry meterRegistry;
    private ObservabilityMetrics metrics;
    private Clock fixedClock;
    private AuditOutboxService outboxService;

    @BeforeEach
    void setUp() {
        meterRegistry = new SimpleMeterRegistry();
        metrics = new ObservabilityMetrics(meterRegistry);
        fixedClock = Clock.fixed(Instant.parse("2026-12-02T02:00:00Z"), ZoneOffset.UTC);
        outboxService = new AuditOutboxService(
                outboxRepository, auditLogRepository, metrics, meterRegistry, fixedClock, null, "worker-a");
    }

    @Test
    @DisplayName("enqueue() preserves durable eventId, saves PENDING outbox item, and increments metric")
    void enqueue_SavesPendingOutboxAndMetrics() {
        LocalDateTime eventTime = LocalDateTime.of(2026, 12, 2, 1, 59, 0);
        AuditLog failed = AuditLog.builder()
                .eventId("durable-evt-1")
                .actorId(10L)
                .actorEmail("admin@example.com")
                .action(AuditAction.USER_ROLE_UPDATE)
                .targetType("USER")
                .targetId("20")
                .outcome(AuditOutcome.SUCCESS)
                .correlationId("corr-1")
                .metadata("{\"token\":\"[REDACTED]\"}")
                .createdAt(eventTime)
                .build();

        when(outboxRepository.save(any(AuditOutbox.class))).thenAnswer(inv -> {
            AuditOutbox o = inv.getArgument(0);
            o.setId(77L);
            return o;
        });

        AuditOutbox saved = outboxService.enqueue(failed, new RuntimeException("Deadlock"));

        assertThat(saved.getEventId()).isEqualTo("durable-evt-1");
        assertThat(saved.getStatus()).isEqualTo(AuditOutboxStatus.PENDING);
        assertThat(saved.isCritical()).isTrue();
        assertThat(saved.getEventCreatedAt()).isEqualTo(eventTime);
        assertThat(saved.getMetadata()).isEqualTo("{\"token\":\"[REDACTED]\"}");
        assertThat(meterRegistry.get("app.audit.outbox.enqueued").tag("critical", "true").counter().count()).isEqualTo(1.0);
    }

    @Test
    @DisplayName("processPendingOutboxEvents() claims atomically, recovers into AuditLog, and clears lease")
    void processPendingOutboxEvents_ClaimsAndRecoversIntoAuditLog() {
        LocalDateTime now = LocalDateTime.now(fixedClock);
        LocalDateTime originalTime = now.minusMinutes(30);
        AuditOutbox item = AuditOutbox.builder()
                .id(5L)
                .eventId("evt-5")
                .action(AuditAction.PAYMENT_COMPLETED)
                .critical(true)
                .outcome(AuditOutcome.SUCCESS)
                .status(AuditOutboxStatus.PENDING)
                .claimedBy("worker-a")
                .claimedAt(now)
                .leaseExpiresAt(now.plusSeconds(60))
                .retryCount(0)
                .maxRetries(5)
                .nextRetryAt(now.minusSeconds(1))
                .eventCreatedAt(originalTime)
                .build();

        when(outboxRepository.findClaimableOutboxIds(
                AuditOutboxStatus.PENDING, now, PageRequest.of(0, AuditOutboxService.DEFAULT_BATCH_SIZE)))
                .thenReturn(List.of(5L));
        when(outboxRepository.claimOutboxItem(
                eq(5L), eq(AuditOutboxStatus.PENDING), eq("worker-a"), eq(now), eq(now.plusSeconds(60))))
                .thenReturn(1);
        when(outboxRepository.findById(5L)).thenReturn(Optional.of(item));
        when(auditLogRepository.existsByEventId("evt-5")).thenReturn(false);

        outboxService.processPendingOutboxEvents();

        ArgumentCaptor<AuditLog> logCaptor = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository).saveAndFlush(logCaptor.capture());
        assertThat(logCaptor.getValue().getEventId()).isEqualTo("evt-5");
        assertThat(logCaptor.getValue().getCreatedAt()).isEqualTo(originalTime);

        assertThat(item.getStatus()).isEqualTo(AuditOutboxStatus.PROCESSED);
        assertThat(item.getClaimedBy()).isNull();
        assertThat(item.getLeaseExpiresAt()).isNull();
        verify(outboxRepository).save(item);
        assertThat(meterRegistry.get("app.audit.outbox.recovered").counter().count()).isEqualTo(1.0);
    }

    @Test
    @DisplayName("processPendingOutboxEvents() skips item when another instance wins the atomic claim")
    void processPendingOutboxEvents_SkipsWhenClaimLost() {
        LocalDateTime now = LocalDateTime.now(fixedClock);
        when(outboxRepository.findClaimableOutboxIds(
                AuditOutboxStatus.PENDING, now, PageRequest.of(0, AuditOutboxService.DEFAULT_BATCH_SIZE)))
                .thenReturn(List.of(12L));
        when(outboxRepository.claimOutboxItem(
                eq(12L), eq(AuditOutboxStatus.PENDING), eq("worker-a"), eq(now), eq(now.plusSeconds(60))))
                .thenReturn(0);

        outboxService.processPendingOutboxEvents();

        verify(outboxRepository, never()).findById(any());
        verifyNoInteractions(auditLogRepository);
    }

    @Test
    @DisplayName("recoverClaimedItem() is idempotent when DataIntegrityViolationException occurs on duplicate eventId")
    void recoverClaimedItem_IdempotentOnDuplicateEventId() {
        LocalDateTime now = LocalDateTime.now(fixedClock);
        AuditOutbox item = AuditOutbox.builder()
                .id(15L)
                .eventId("evt-dup")
                .action(AuditAction.ORDER_CREATE)
                .critical(true)
                .outcome(AuditOutcome.SUCCESS)
                .status(AuditOutboxStatus.PENDING)
                .claimedBy("worker-a")
                .retryCount(0)
                .maxRetries(5)
                .nextRetryAt(now)
                .eventCreatedAt(now)
                .build();

        when(outboxRepository.findById(15L)).thenReturn(Optional.of(item));
        when(auditLogRepository.existsByEventId("evt-dup")).thenReturn(false, true);
        doThrow(new DataIntegrityViolationException("Duplicate uq_audit_logs_event_id"))
                .when(auditLogRepository).saveAndFlush(any());

        outboxService.recoverClaimedItem(15L);

        assertThat(item.getStatus()).isEqualTo(AuditOutboxStatus.PROCESSED);
        assertThat(item.getClaimedBy()).isNull();
        verify(outboxRepository).save(item);
    }

    @Test
    @DisplayName("recoverClaimedItem() clears lease, applies exponential backoff, and transitions to DEAD_LETTER at maxRetries")
    void recoverClaimedItem_BackoffAndDeadLetter() {
        LocalDateTime now = LocalDateTime.now(fixedClock);
        AuditOutbox item = AuditOutbox.builder()
                .id(9L)
                .eventId("evt-9")
                .action(AuditAction.ORDER_CREATE)
                .critical(true)
                .outcome(AuditOutcome.SUCCESS)
                .status(AuditOutboxStatus.PENDING)
                .claimedBy("worker-a")
                .claimedAt(now)
                .leaseExpiresAt(now.plusSeconds(60))
                .retryCount(4)
                .maxRetries(5)
                .nextRetryAt(now)
                .eventCreatedAt(now)
                .build();

        when(outboxRepository.findById(9L)).thenReturn(Optional.of(item));
        when(auditLogRepository.existsByEventId("evt-9")).thenReturn(false);
        doThrow(new RuntimeException("Still down")).when(auditLogRepository).saveAndFlush(any());

        outboxService.recoverClaimedItem(9L);

        assertThat(item.getRetryCount()).isEqualTo(5);
        assertThat(item.getStatus()).isEqualTo(AuditOutboxStatus.DEAD_LETTER);
        assertThat(item.getClaimedBy()).isNull();
        assertThat(item.getLeaseExpiresAt()).isNull();
        assertThat(meterRegistry.get("app.audit.outbox.dead.letter").counter().count()).isEqualTo(1.0);
    }

    @Test
    @DisplayName("purgeProcessedOutboxEvents() only deletes PROCESSED rows older than 30 days")
    void purgeProcessedOutboxEvents_UsesProcessedStatusAnd30DayCutoff() {
        when(outboxRepository.deleteProcessedOlderThan(
                AuditOutboxStatus.PROCESSED, LocalDateTime.now(fixedClock).minusDays(30)))
                .thenReturn(12);

        int deleted = outboxService.purgeProcessedOutboxEvents();

        assertThat(deleted).isEqualTo(12);
        verifyNoInteractions(auditLogRepository);
    }
}
