-- V27: Database-backed coordination table for cluster-wide singleton scheduled jobs
CREATE TABLE scheduled_job_locks (
    job_name VARCHAR(100) NOT NULL PRIMARY KEY,
    locked_until TIMESTAMP NOT NULL,
    locked_at TIMESTAMP NOT NULL,
    locked_by VARCHAR(120) NOT NULL,
    last_completed_at TIMESTAMP NULL,
    last_status VARCHAR(32) NULL,
    last_error VARCHAR(500) NULL
);
