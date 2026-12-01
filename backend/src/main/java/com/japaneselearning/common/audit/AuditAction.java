package com.japaneselearning.common.audit;

/**
 * Enumeration of sensitive security, administrative, and business actions
 * tracked by the append-only audit trail.
 */
public enum AuditAction {
    // --- Authentication & Session Actions ---
    AUTH_LOGIN(false),
    AUTH_LOGOUT(false),
    AUTH_REGISTER(false),
    AUTH_REFRESH_TOKEN(false),
    AUTH_TOKEN_REVOKED(true),
    PASSWORD_CHANGE(true),

    // --- User & Access Control Actions ---
    USER_LOCK(true),
    USER_UNLOCK(true),
    USER_DELETE(true),
    USER_ROLE_UPDATE(true),
    USER_PROFILE_UPDATE(false),

    // --- Course & Curriculum Actions ---
    COURSE_CREATE(false),
    COURSE_UPDATE(false),
    COURSE_DELETE(false),
    COURSE_PUBLISH(false),
    LESSON_CREATE(false),
    LESSON_UPDATE(false),
    LESSON_DELETE(false),

    // --- Enrollment Actions ---
    COURSE_ENROLLMENT_CREATE(true),

    // --- Order & Financial Actions ---
    ORDER_CREATE(true),
    ORDER_STATUS_UPDATE(true),
    PAYMENT_INITIATED(true),
    PAYMENT_COMPLETED(true),
    PAYMENT_CANCELLED(true),
    PAYMENT_FAILED(true),
    PAYMENT_WEBHOOK_RECEIVED(true);

    private final boolean critical;

    AuditAction(boolean critical) {
        this.critical = critical;
    }

    /**
     * Critical actions (security, access control, financial, enrollment) require
     * durable persistence/outbox guarantees and must never be silently lost.
     */
    public boolean isCritical() {
        return critical;
    }
}
