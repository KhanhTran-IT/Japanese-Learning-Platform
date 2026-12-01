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
import org.springframework.data.domain.PageRequest;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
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
        fixedClock = Clock.fixed(Instant.parse("2026-12-01T02:00:00Z"), ZoneOffset.UTC);
        outboxService = new AuditOutboxService(outboxRepository, auditLogRepository, metrics, meterRegistry, fixedClock);
    }

    @Test
    @DisplayName("enqueue() persists PENDING outbox item and increments enqueued metric")
    void enqueue_SavesPendingOutboxAndMetrics() {
        LocalDateTime eventTime = LocalDateTime.of(2026, 12, 1, 1, 59, 0);
        AuditLog failed = AuditLog.builder()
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

        assertThat(saved.getStatus()).isEqualTo(AuditOutboxStatus.PENDING);
        assertThat(saved.isCritical()).isTrue();
        assertThat(saved.getEventCreatedAt()).isEqualTo(eventTime);
        assertThat(saved.getMetadata()).isEqualTo("{\"token\":\"[REDACTED]\"}");
        assertThat(meterRegistry.get("app.audit.outbox.enqueued").tag("critical", "true").counter().count()).isEqualTo(1.0);
    }

    @Test
    @DisplayName("processPendingOutboxEvents() recovers due item into immutable AuditLog and marks PROCESSED")
    void processPendingOutboxEvents_RecoversIntoAuditLog() {
        LocalDateTime originalTime = LocalDateTime.of(2026, 12, 1, 1, 30, 0);
        AuditOutbox item = AuditOutbox.builder()
                .id(5L)
                .eventId("evt-5")
                .action(AuditAction.PAYMENT_COMPLETED)
                .critical(true)
                .outcome(AuditOutcome.SUCCESS)
                .status(AuditOutboxStatus.PENDING)
                .retryCount(0)
                .maxRetries(5)
                .nextRetryAt(LocalDateTime.now(fixedClock).minusSeconds(1))
                .eventCreatedAt(originalTime)
                .build();

        when(outboxRepository.findDueOutboxEvents(
                AuditOutboxStatus.PENDING, LocalDateTime.now(fixedClock), PageRequest.of(0, AuditOutboxService.DEFAULT_BATCH_SIZE)))
                .thenReturn(List.of(item));
        when(outboxRepository.findById(5L)).thenReturn(Optional.of(item));

        outboxService.processPendingOutboxEvents();

        ArgumentCaptor<AuditLog> logCaptor = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository).save(logCaptor.capture());
        assertThat(logCaptor.getValue().getCreatedAt()).isEqualTo(originalTime);
        assertThat(logCaptor.getValue().getAction()).isEqualTo(AuditAction.PAYMENT_COMPLETED);

        assertThat(item.getStatus()).isEqualTo(AuditOutboxStatus.PROCESSED);
        verify(outboxRepository).save(item);
        assertThat(meterRegistry.get("app.audit.outbox.recovered").counter().count()).isEqualTo(1.0);
    }

    @Test
    @DisplayName("processSingleOutboxItem() applies exponential backoff and transitions to DEAD_LETTER at maxRetries")
    void processSingleOutboxItem_BackoffAndDeadLetter() {
        AuditOutbox item = AuditOutbox.builder()
                .id(9L)
                .eventId("evt-9")
                .action(AuditAction.ORDER_CREATE)
                .critical(true)
                .outcome(AuditOutcome.SUCCESS)
                .status(AuditOutboxStatus.PENDING)
                .retryCount(4)
                .maxRetries(5)
                .nextRetryAt(LocalDateTime.now(fixedClock))
                .eventCreatedAt(LocalDateTime.now(fixedClock))
                .build();

        when(outboxRepository.findById(9L)).thenReturn(Optional.of(item));
        doThrow(new RuntimeException("Still down")).when(auditLogRepository).save(any());

        outboxService.processSingleOutboxItem(9L);

        assertThat(item.getRetryCount()).isEqualTo(5);
        assertThat(item.getStatus()).isEqualTo(AuditOutboxStatus.DEAD_LETTER);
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
