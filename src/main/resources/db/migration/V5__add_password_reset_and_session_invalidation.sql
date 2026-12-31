-- V5__add_password_reset_and_session_invalidation.sql

ALTER TABLE users
    ADD COLUMN password_changed_at_utc DATETIME(6) NULL AFTER password_hash;

CREATE TABLE password_reset_requests (
    reset_request_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    user_id BIGINT UNSIGNED NOT NULL,
    email_normalized VARCHAR(254) NOT NULL,
    otp_hash VARCHAR(255) NOT NULL,
    otp_expires_at_utc DATETIME(6) NOT NULL,
    otp_attempts INT NOT NULL DEFAULT 0,
    otp_max_attempts INT NOT NULL DEFAULT 5,
    otp_verified_at_utc DATETIME(6) NULL,
    reset_ticket_hash VARCHAR(255) NULL,
    reset_ticket_expires_at_utc DATETIME(6) NULL,
    used_at_utc DATETIME(6) NULL,
    request_ip VARCHAR(64) NULL,
    last_attempt_at_utc DATETIME(6) NULL,
    created_at_utc DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at_utc DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
        ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_password_reset_requests PRIMARY KEY (reset_request_id),
    CONSTRAINT fk_password_reset_requests_user FOREIGN KEY (user_id)
        REFERENCES users (user_id) ON DELETE CASCADE,
    CONSTRAINT chk_pr_otp_attempts CHECK (otp_attempts >= 0),
    CONSTRAINT chk_pr_otp_max_attempts CHECK (otp_max_attempts > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE INDEX idx_password_reset_email_created
    ON password_reset_requests (email_normalized, created_at_utc);
CREATE INDEX idx_password_reset_user_created
    ON password_reset_requests (user_id, created_at_utc);
CREATE INDEX idx_password_reset_ticket_expiry
    ON password_reset_requests (reset_ticket_expires_at_utc);
