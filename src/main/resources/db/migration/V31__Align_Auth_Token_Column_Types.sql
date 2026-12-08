-- As entidades usam String com comprimento definido, que o Hibernate valida como VARCHAR.
-- Os identificadores são UUIDs ASCII; uma collation comum preserva as chaves estrangeiras.
ALTER TABLE refresh_tokens
    DROP FOREIGN KEY fk_refresh_tokens_session,
    DROP FOREIGN KEY fk_refresh_tokens_replaced_by;

ALTER TABLE auth_sessions
    MODIFY COLUMN id VARCHAR(36) CHARACTER SET ascii COLLATE ascii_bin NOT NULL;

ALTER TABLE refresh_tokens
    MODIFY COLUMN jti VARCHAR(36) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
    MODIFY COLUMN session_id VARCHAR(36) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
    MODIFY COLUMN token_hash VARCHAR(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
    MODIFY COLUMN replaced_by_jti VARCHAR(36) CHARACTER SET ascii COLLATE ascii_bin NULL;

ALTER TABLE refresh_tokens
    ADD CONSTRAINT fk_refresh_tokens_session
        FOREIGN KEY (session_id) REFERENCES auth_sessions (id)
        ON DELETE CASCADE,
    ADD CONSTRAINT fk_refresh_tokens_replaced_by
        FOREIGN KEY (replaced_by_jti) REFERENCES refresh_tokens (jti)
        ON DELETE SET NULL;