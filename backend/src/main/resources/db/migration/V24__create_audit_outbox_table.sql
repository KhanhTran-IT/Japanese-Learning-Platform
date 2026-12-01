-- V24: Create durable outbox table for failed/retryable audit events
CREATE TABLE audit_outbox (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    event_id VARCHAR(64) NOT NULL UNIQUE,
    actor_id BIGINT NULL,
    actor_email VARCHAR(150) NULL,
    actor_role VARCHAR(100) NULL,
    action VARCHAR(64) NOT NULL,
    critical BOOLEAN NOT NULL DEFAULT FALSE,
    target_type VARCHAR(64) NULL,
    target_id VARCHAR(64) NULL,
    outcome VARCHAR(20) NOT NULL,
    error_message VARCHAR(500) NULL,
    correlation_id VARCHAR(64) NULL,
    client_ip VARCHAR(45) NULL,
    user_agent VARCHAR(255) NULL,
    metadata TEXT NULL,
    status VARCHAR(20) NOT NULL,
    retry_count INT NOT NULL DEFAULT 0,
    max_retries INT NOT NULL DEFAULT 5,
    next_retry_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    last_error VARCHAR(500) NULL,
    event_created_at TIMESTAMP NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_audit_outbox_status_retry ON audit_outbox (status, next_retry_at);
CREATE INDEX idx_audit_outbox_created_at ON audit_outbox (created_at);
