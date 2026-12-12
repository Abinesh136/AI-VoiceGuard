-- ============================================================================
-- VoiceGuard Phase 1: Database Initialization Script
-- Target RDBMS: MySQL 8.0+
-- Purpose: Creates the voiceguard_db schema with full Unicode (UTF8MB4) support.
-- ============================================================================

CREATE DATABASE IF NOT EXISTS voiceguard_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE voiceguard_db;

-- Optional (Recommended for least-privilege security):
-- Run the statements below as MySQL root, replacing 'REPLACE_WITH_STRONG_PASSWORD'
-- with your own local password, then set DB_USERNAME=voiceguard_user and
-- DB_PASSWORD=<your_password> as environment variables before starting Spring Boot.
--
-- CREATE USER IF NOT EXISTS 'voiceguard_user'@'localhost'
--     IDENTIFIED BY 'REPLACE_WITH_STRONG_PASSWORD';
-- GRANT ALL PRIVILEGES ON voiceguard_db.* TO 'voiceguard_user'@'localhost';
-- FLUSH PRIVILEGES;

-- Verify database creation and active character set
SELECT SCHEMA_NAME, DEFAULT_CHARACTER_SET_NAME, DEFAULT_COLLATION_NAME
FROM information_schema.SCHEMATA
WHERE SCHEMA_NAME = 'voiceguard_db';
