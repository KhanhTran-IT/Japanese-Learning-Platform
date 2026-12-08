-- V28: Enforce at most one active PENDING payment per order and store payment_url for idempotent retries
ALTER TABLE payments
    ADD COLUMN payment_url VARCHAR(2048) NULL,
    ADD COLUMN pending_order_id BIGINT NULL;

ALTER TABLE payments
    ADD CONSTRAINT uq_payments_pending_order UNIQUE (pending_order_id);
