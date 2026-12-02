-- V25: Harden audit_outbox and audit_logs for multi-instance horizontal scaling
ALTER TABLE audit_logs
    ADD COLUMN event_id VARCHAR(64) NULL;

ALTER TABLE audit_logs
    ADD CONSTRAINT uq_audit_logs_event_id UNIQUE (event_id);

ALTER TABLE audit_outbox ADD COLUMN claimed_by VARCHAR(100) NULL;
ALTER TABLE audit_outbox ADD COLUMN claimed_at TIMESTAMP NULL;
ALTER TABLE audit_outbox ADD COLUMN lease_expires_at TIMESTAMP NULL;

CREATE INDEX idx_audit_outbox_claimable
    ON audit_outbox (status, next_retry_at, lease_expires_at);
