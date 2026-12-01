package com.japaneselearning.common.audit;

public enum AuditOutboxStatus {
    PENDING,
    PROCESSED,
    DEAD_LETTER
}
