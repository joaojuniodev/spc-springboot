CREATE TABLE IF NOT EXISTS refresh_tokens (
    jti CHAR(36) NOT NULL,
    session_id CHAR(36) NOT NULL,
    token_hash CHAR(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
    issued_at DATETIME(6) NOT NULL,
    expires_at DATETIME(6) NOT NULL,
    consumed_at DATETIME(6) NULL,
    replaced_by_jti CHAR(36) NULL,
    PRIMARY KEY (jti),
    UNIQUE INDEX uq_refresh_tokens_token_hash (token_hash),
    INDEX idx_refresh_tokens_session_id (session_id),
    INDEX idx_refresh_tokens_expires_at (expires_at),
    CONSTRAINT fk_refresh_tokens_session
        FOREIGN KEY (session_id) REFERENCES auth_sessions (id)
        ON DELETE CASCADE,
    CONSTRAINT fk_refresh_tokens_replaced_by
        FOREIGN KEY (replaced_by_jti) REFERENCES refresh_tokens (jti)
        ON DELETE SET NULL
) ENGINE=InnoDB;
