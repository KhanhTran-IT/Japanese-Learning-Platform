package com.japaneselearning.module_auth.service;

import com.japaneselearning.common.observability.ObservabilityMetrics;
import com.japaneselearning.common.scheduling.ScheduledJobCoordinator;
import com.japaneselearning.module_auth.repository.RefreshTokenRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Pageable;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TokenCleanupSchedulerTest {

    private static final Clock FIXED_CLOCK =
            Clock.fixed(Instant.parse("2026-12-12T02:00:00Z"), ZoneOffset.UTC);

    @Mock
    private RefreshTokenRepository refreshTokenRepository;

    @Mock
    private ObservabilityMetrics observabilityMetrics;

    @Mock
    private ScheduledJobCoordinator jobCoordinator;

    private TokenCleanupScheduler scheduler;

    @BeforeEach
    void setUp() {
        scheduler = new TokenCleanupScheduler(
                refreshTokenRepository,
                FIXED_CLOCK,
                null,
                null,
                observabilityMetrics
        );
    }

    @Test
    void cleanupTokens_CallsBatchedCleanupAndReturnsDeletedCount() {
        when(refreshTokenRepository.findExpiredTokenIds(any(LocalDateTime.class), any(Pageable.class)))
                .thenReturn(List.of(1L, 2L, 3L, 4L));
        when(refreshTokenRepository.deleteBatchByIdsIfEligible(eq(List.of(1L, 2L, 3L, 4L)), any(LocalDateTime.class)))
                .thenReturn(4);
        when(refreshTokenRepository.findRevokedTokenIds(any(Pageable.class)))
                .thenReturn(List.of(5L, 6L, 7L));
        when(refreshTokenRepository.deleteBatchByIdsIfEligible(eq(List.of(5L, 6L, 7L)), any(LocalDateTime.class)))
                .thenReturn(3);

        int count = scheduler.cleanupTokens();

        assertThat(count).isEqualTo(7);
        verify(observabilityMetrics).recordTokenCleanupBatch("expired", 4);
        verify(observabilityMetrics).recordTokenCleanupBatch("revoked", 3);
        verify(observabilityMetrics).recordTokenCleanupRun(eq("success"), anyLong());
    }

    @Test
    void cleanupExpiredOrRevokedTokens_RepeatableWhenNoTokensLeft() {
        when(refreshTokenRepository.findExpiredTokenIds(any(LocalDateTime.class), any(Pageable.class)))
                .thenReturn(List.of());
        when(refreshTokenRepository.findRevokedTokenIds(any(Pageable.class)))
                .thenReturn(List.of());

        int count = scheduler.cleanupExpiredOrRevokedTokens();

        assertThat(count).isEqualTo(0);
        verify(refreshTokenRepository, never()).deleteBatchByIdsIfEligible(any(), any());
        verify(observabilityMetrics).recordTokenCleanupRun(eq("success"), anyLong());
    }

    @Test
    void cleanupExpiredOrRevokedTokens_StopsAtMaxBatchesAndRecordsPartialOutcome() {
        when(refreshTokenRepository.findExpiredTokenIds(any(LocalDateTime.class), any(Pageable.class)))
                .thenReturn(List.of(1L, 2L), List.of(3L, 4L));
        when(refreshTokenRepository.deleteBatchByIdsIfEligible(any(), any(LocalDateTime.class)))
                .thenReturn(2);

        int count = scheduler.cleanupExpiredOrRevokedTokens(2, 2);

        assertThat(count).isEqualTo(4);
        verify(refreshTokenRepository, times(2)).findExpiredTokenIds(any(LocalDateTime.class), any(Pageable.class));
        verify(refreshTokenRepository, never()).findRevokedTokenIds(any(Pageable.class));
        verify(observabilityMetrics, times(2)).recordTokenCleanupBatch("expired", 2);
        verify(observabilityMetrics).recordTokenCleanupRun(eq("partial"), anyLong());
    }

    @Test
    void cleanupExpiredOrRevokedTokens_PropagatesExceptionAndRecordsFailureMetric() {
        when(refreshTokenRepository.findExpiredTokenIds(any(LocalDateTime.class), any(Pageable.class)))
                .thenReturn(List.of(1L, 2L));
        when(refreshTokenRepository.deleteBatchByIdsIfEligible(any(), any(LocalDateTime.class)))
                .thenThrow(new DataIntegrityViolationException("Database locked"));

        assertThrows(DataIntegrityViolationException.class, () -> scheduler.cleanupExpiredOrRevokedTokens());

        verify(observabilityMetrics).recordTokenCleanupRun(eq("failure"), anyLong());
    }

    @Test
    void cleanupTokens_RespectsScheduledJobCoordinatorLockSkipped() {
        TokenCleanupScheduler coordinatedScheduler = new TokenCleanupScheduler(
                refreshTokenRepository,
                FIXED_CLOCK,
                jobCoordinator,
                null,
                observabilityMetrics
        );
        when(jobCoordinator.runWithLock(
                eq(TokenCleanupScheduler.JOB_NAME),
                any(Duration.class),
                any(Duration.class),
                any()))
                .thenReturn(Optional.empty());

        int count = coordinatedScheduler.cleanupTokens();

        assertThat(count).isZero();
        verifyNoInteractions(refreshTokenRepository);
    }
}
