package com.japaneselearning.module_auth.service;

import com.japaneselearning.common.scheduling.ScheduledJobCoordinator;
import com.japaneselearning.module_auth.repository.RefreshTokenRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;

@Service
@Slf4j
public class TokenCleanupScheduler {

    public static final String JOB_NAME = "token-cleanup";
    private static final Duration LOCK_AT_MOST = Duration.ofMinutes(15);
    private static final Duration LOCK_AT_LEAST = Duration.ofSeconds(30);

    private final RefreshTokenRepository refreshTokenRepository;
    private final Clock clock;
    private final ScheduledJobCoordinator jobCoordinator;
    private final TransactionTemplate transactionTemplate;

    public TokenCleanupScheduler(RefreshTokenRepository refreshTokenRepository) {
        this(refreshTokenRepository, Clock.systemUTC(), null, null);
    }

    public TokenCleanupScheduler(RefreshTokenRepository refreshTokenRepository, Clock clock) {
        this(refreshTokenRepository, clock, null, null);
    }

    @Autowired
    public TokenCleanupScheduler(
            RefreshTokenRepository refreshTokenRepository,
            Clock clock,
            @Autowired(required = false) ScheduledJobCoordinator jobCoordinator,
            @Autowired(required = false) PlatformTransactionManager transactionManager) {
        this.refreshTokenRepository = refreshTokenRepository;
        this.clock = clock != null ? clock : Clock.systemUTC();
        this.jobCoordinator = jobCoordinator;
        this.transactionTemplate = transactionManager != null ? new TransactionTemplate(transactionManager) : null;
    }

    /**
     * Run daily at 2:00 AM (or per configured cron) to clean up expired and revoked refresh tokens
     * to prevent database bloat and prune obsolete sessions.
     */
    @Scheduled(cron = "${app.jwt.token-cleanup-cron:0 0 2 * * ?}")
    public int cleanupTokens() {
        if (jobCoordinator == null) {
            return executeInTransaction();
        }
        return jobCoordinator.runWithLock(JOB_NAME, LOCK_AT_MOST, LOCK_AT_LEAST, this::executeInTransaction)
                .orElse(0);
    }

    private int executeInTransaction() {
        if (transactionTemplate != null) {
            Integer deleted = transactionTemplate.execute(status -> cleanupExpiredOrRevokedTokens());
            return deleted != null ? deleted : 0;
        }
        return cleanupExpiredOrRevokedTokens();
    }

    /**
     * Transactional and repeatable cleanup of expired or revoked tokens.
     * Guaranteed not to delete or affect active sessions (where revoked = false AND expiredAt >= now).
     *
     * @return the number of deleted records
     */
    @Transactional
    public int cleanupExpiredOrRevokedTokens() {
        log.info("Starting cleanup of expired or revoked refresh tokens...");
        LocalDateTime now = LocalDateTime.now(clock);
        int deletedCount = refreshTokenRepository.deleteExpiredOrRevoked(now);
        log.info("Successfully cleaned up {} expired or revoked refresh token(s).", deletedCount);
        return deletedCount;
    }
}
