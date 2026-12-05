package com.japaneselearning.module_payment.scheduler;

import com.japaneselearning.common.scheduling.ScheduledJobCoordinator;
import com.japaneselearning.module_payment.policy.PaymentRetentionPolicy;
import com.japaneselearning.module_payment.service.PaymentService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;

/**
 * Scheduled background job executing the payment data retention policy.
 * Prunes technical raw gateway responses older than the configured threshold (default 90 days),
 * preserving statutory financial accounting records.
 */
@Component
@Slf4j
public class PaymentRetentionScheduler {

    public static final String JOB_NAME = "payment-retention";
    private static final Duration LOCK_AT_MOST = Duration.ofMinutes(15);
    private static final Duration LOCK_AT_LEAST = Duration.ofSeconds(30);

    private final PaymentService paymentService;
    private final ScheduledJobCoordinator jobCoordinator;

    public PaymentRetentionScheduler(PaymentService paymentService) {
        this(paymentService, null);
    }

    @Autowired
    public PaymentRetentionScheduler(
            PaymentService paymentService,
            @Autowired(required = false) ScheduledJobCoordinator jobCoordinator) {
        this.paymentService = paymentService;
        this.jobCoordinator = jobCoordinator;
    }

    @Value("${app.payment.retention.raw-payload-days:90}")
    private int rawPayloadRetentionDays = PaymentRetentionPolicy.DEFAULT_RAW_PAYLOAD_RETENTION_DAYS;

    /**
     * Daily background job running at 3:00 AM (or per configured cron) to purge expired payment raw payloads.
     */
    @Scheduled(cron = "${app.payment.retention.cron:0 0 3 * * ?}")
    public int cleanupExpiredPaymentPayloads() {
        log.debug("Starting scheduled cleanup of expired payment raw responses...");
        if (jobCoordinator == null) {
            return paymentService.purgeExpiredPaymentPayloads(rawPayloadRetentionDays);
        }
        return jobCoordinator.runWithLock(
                        JOB_NAME,
                        LOCK_AT_MOST,
                        LOCK_AT_LEAST,
                        () -> paymentService.purgeExpiredPaymentPayloads(rawPayloadRetentionDays))
                .orElse(0);
    }
}
