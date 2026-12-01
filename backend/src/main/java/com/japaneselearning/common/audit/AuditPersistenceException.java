package com.japaneselearning.common.audit;

/**
 * Thrown when a critical audit event cannot be durably persisted to either
 * {@code audit_logs} or the fallback {@code audit_outbox}.
 */
public class AuditPersistenceException extends RuntimeException {

    public AuditPersistenceException(String message, Throwable cause) {
        super(message, cause);
    }
}
