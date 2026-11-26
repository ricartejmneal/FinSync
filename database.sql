CREATE DATABASE IF NOT EXISTS finsync
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE finsync;

CREATE TABLE IF NOT EXISTS finsync_users (
    id BIGINT NOT NULL AUTO_INCREMENT,
    email VARCHAR(254) NOT NULL,
    full_name VARCHAR(120) NOT NULL,
    password_salt VARCHAR(64) NOT NULL,
    password_hash VARCHAR(64) NOT NULL,
    recovery_salt VARCHAR(64) NULL,
    recovery_hash VARCHAR(64) NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_finsync_users_email (email)
);
