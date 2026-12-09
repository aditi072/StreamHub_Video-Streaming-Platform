-- V2: Module 1 additions.

-- 1. Admins can disable a user. Existing users stay enabled (DEFAULT 1).
--    BIT(1) is the type Hibernate expects for a Java boolean on MySQL.
ALTER TABLE users ADD COLUMN enabled BIT(1) NOT NULL DEFAULT 1;

-- 2. Refresh tokens. We store only a SHA-256 hash of each token, never the token itself,
--    so a leaked database cannot be used to log in as anyone.
CREATE TABLE refresh_tokens (
    id         BIGINT      NOT NULL AUTO_INCREMENT,
    user_id    BIGINT      NOT NULL,
    token_hash VARCHAR(64) NOT NULL,
    expires_at DATETIME(6) NOT NULL,
    revoked    BIT(1)      NOT NULL DEFAULT 0,
    created_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_refresh_tokens_token_hash UNIQUE (token_hash),
    CONSTRAINT fk_refresh_tokens_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);

-- "Revoke all tokens of user X" looks rows up by user_id, so index it.
CREATE INDEX idx_refresh_tokens_user_id ON refresh_tokens (user_id);
