-- V1: the users table exactly as it already existed (Hibernate created it with ddl-auto=update).
-- On a brand-new database Flyway runs this file.
-- On your existing local database Flyway skips it: "baseline-version=1" in application.properties
-- tells Flyway "everything up to V1 is already there".

CREATE TABLE users (
    id         BIGINT       NOT NULL AUTO_INCREMENT,
    username   VARCHAR(255) NOT NULL,
    full_name  VARCHAR(100),
    email      VARCHAR(255) NOT NULL,
    password   VARCHAR(255) NOT NULL,
    role       ENUM ('ADMIN', 'CREATOR', 'USER') NOT NULL,
    created_at DATETIME(6),
    updated_at DATETIME(6),
    PRIMARY KEY (id),
    CONSTRAINT uk_users_username UNIQUE (username),
    CONSTRAINT uk_users_email UNIQUE (email)
);
