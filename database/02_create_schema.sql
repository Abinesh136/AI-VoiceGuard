-- ============================================================================
-- VoiceGuard Phase 2: Complete Relational Database Schema
-- Target RDBMS: MySQL 8.0+
-- Database: voiceguard_db
-- ============================================================================

USE voiceguard_db;

-- 1. CALLS TABLE: Stores high-level Voice AI phone call records
CREATE TABLE IF NOT EXISTS calls (
    id BIGINT NOT NULL AUTO_INCREMENT,
    call_id VARCHAR(64) NOT NULL,
    agent_id VARCHAR(64) NOT NULL,
    customer_ref VARCHAR(64) NOT NULL,
    call_status VARCHAR(32) NOT NULL,
    language VARCHAR(32) NOT NULL,
    duration_seconds INT NOT NULL,
    total_latency_ms BIGINT NOT NULL,
    call_cost DECIMAL(10, 4) NOT NULL,
    call_start_time DATETIME(6) NOT NULL,
    call_end_time DATETIME(6) NULL,
    failure_reason VARCHAR(500) NULL,
    reference_transcript TEXT NULL,
    asr_transcript TEXT NULL,
    llm_response TEXT NULL,
    asr_confidence DOUBLE NULL,
    word_error_rate DOUBLE NULL,
    audio_snr_db DOUBLE NULL,
    detected_intent VARCHAR(64) NULL,
    is_simulated BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    CONSTRAINT pk_calls PRIMARY KEY (id),
    CONSTRAINT uk_calls_call_id UNIQUE (call_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_calls_status ON calls (call_status);
CREATE INDEX idx_calls_agent_id ON calls (agent_id);
CREATE INDEX idx_calls_language ON calls (language);
CREATE INDEX idx_calls_start_time ON calls (call_start_time);
CREATE INDEX idx_calls_latency ON calls (total_latency_ms);

-- 2. CALL_EVENTS TABLE: Stores stage-by-stage pipeline events (ASR, LLM, TTS, TELEPHONY, WEBHOOK)
CREATE TABLE IF NOT EXISTS call_events (
    id BIGINT NOT NULL AUTO_INCREMENT,
    event_id VARCHAR(64) NOT NULL,
    call_record_id BIGINT NOT NULL,
    component VARCHAR(32) NOT NULL,
    event_type VARCHAR(64) NOT NULL,
    event_status VARCHAR(32) NOT NULL,
    latency_ms BIGINT NOT NULL DEFAULT 0,
    error_code VARCHAR(64) NULL,
    error_message VARCHAR(500) NULL,
    event_payload TEXT NULL,
    event_timestamp DATETIME(6) NOT NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    CONSTRAINT pk_call_events PRIMARY KEY (id),
    CONSTRAINT uk_call_events_event_id UNIQUE (event_id),
    CONSTRAINT fk_call_events_call FOREIGN KEY (call_record_id)
        REFERENCES calls (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_events_call_record_id ON call_events (call_record_id);
CREATE INDEX idx_events_component ON call_events (component);
CREATE INDEX idx_events_status ON call_events (event_status);
CREATE INDEX idx_events_timestamp ON call_events (event_timestamp);

-- 3. WEBHOOK_LOGS TABLE: Tracks external webhook deliveries, HTTP status codes, and retries
CREATE TABLE IF NOT EXISTS webhook_logs (
    id BIGINT NOT NULL AUTO_INCREMENT,
    webhook_id VARCHAR(64) NOT NULL,
    call_record_id BIGINT NOT NULL,
    destination_endpoint VARCHAR(255) NOT NULL,
    http_method VARCHAR(16) NOT NULL DEFAULT 'POST',
    idempotency_key VARCHAR(64) NULL,
    http_status_code INT NULL,
    delivery_status VARCHAR(32) NOT NULL,
    retry_count INT NOT NULL DEFAULT 0,
    request_timestamp DATETIME(6) NOT NULL,
    response_timestamp DATETIME(6) NULL,
    error_details VARCHAR(500) NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    CONSTRAINT pk_webhook_logs PRIMARY KEY (id),
    CONSTRAINT uk_webhook_logs_webhook_id UNIQUE (webhook_id),
    CONSTRAINT fk_webhook_logs_call FOREIGN KEY (call_record_id)
        REFERENCES calls (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_webhooks_call_record_id ON webhook_logs (call_record_id);
CREATE INDEX idx_webhooks_status ON webhook_logs (delivery_status);
CREATE INDEX idx_webhooks_http_code ON webhook_logs (http_status_code);
CREATE INDEX idx_webhooks_endpoint ON webhook_logs (destination_endpoint);

-- 4. FAILURES TABLE: Stores rule-based detected failures for calls and components
CREATE TABLE IF NOT EXISTS failures (
    id BIGINT NOT NULL AUTO_INCREMENT,
    failure_id VARCHAR(64) NOT NULL,
    call_record_id BIGINT NOT NULL,
    component VARCHAR(32) NOT NULL,
    failure_category VARCHAR(32) NOT NULL,
    severity VARCHAR(16) NOT NULL,
    error_description VARCHAR(500) NOT NULL,
    automated_detection BOOLEAN NOT NULL DEFAULT TRUE,
    detection_timestamp DATETIME(6) NOT NULL,
    investigation_status VARCHAR(32) NOT NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    CONSTRAINT pk_failures PRIMARY KEY (id),
    CONSTRAINT uk_failures_failure_id UNIQUE (failure_id),
    CONSTRAINT fk_failures_call FOREIGN KEY (call_record_id)
        REFERENCES calls (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_failures_call_record_id ON failures (call_record_id);
CREATE INDEX idx_failures_component ON failures (component);
CREATE INDEX idx_failures_category ON failures (failure_category);
CREATE INDEX idx_failures_status ON failures (investigation_status);
CREATE INDEX idx_failures_detection_time ON failures (detection_timestamp);

-- 5. RCA_REPORTS TABLE: Stores evidence-based Root Cause Analysis reports
CREATE TABLE IF NOT EXISTS rca_reports (
    id BIGINT NOT NULL AUTO_INCREMENT,
    report_id VARCHAR(64) NOT NULL,
    call_record_id BIGINT NOT NULL,
    problem_description TEXT NOT NULL,
    affected_component VARCHAR(32) NOT NULL,
    failure_category VARCHAR(32) NOT NULL,
    suspected_root_cause TEXT NOT NULL,
    verified_root_cause TEXT NULL,
    supporting_evidence TEXT NOT NULL,
    confidence_score DECIMAL(5, 2) NOT NULL,
    severity VARCHAR(16) NOT NULL,
    customer_impact VARCHAR(500) NOT NULL,
    recommended_action TEXT NOT NULL,
    verification_results TEXT NULL,
    resolution_status VARCHAR(32) NOT NULL,
    human_verified BOOLEAN NOT NULL DEFAULT FALSE,
    investigation_timestamp DATETIME(6) NOT NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    CONSTRAINT pk_rca_reports PRIMARY KEY (id),
    CONSTRAINT uk_rca_reports_report_id UNIQUE (report_id),
    CONSTRAINT fk_rca_reports_call FOREIGN KEY (call_record_id)
        REFERENCES calls (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_rca_call_record_id ON rca_reports (call_record_id);
CREATE INDEX idx_rca_status ON rca_reports (resolution_status);
CREATE INDEX idx_rca_severity ON rca_reports (severity);
CREATE INDEX idx_rca_category ON rca_reports (failure_category);

-- 6. INVESTIGATION_NOTES TABLE: Analyst notes and verification logs attached to RCA reports
CREATE TABLE IF NOT EXISTS investigation_notes (
    id BIGINT NOT NULL AUTO_INCREMENT,
    rca_report_id BIGINT NOT NULL,
    author VARCHAR(64) NOT NULL,
    note_content TEXT NOT NULL,
    is_verification_note BOOLEAN NOT NULL DEFAULT FALSE,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    CONSTRAINT pk_investigation_notes PRIMARY KEY (id),
    CONSTRAINT fk_notes_rca_report FOREIGN KEY (rca_report_id)
        REFERENCES rca_reports (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_notes_rca_report_id ON investigation_notes (rca_report_id);

-- Verify all 6 tables exist
SHOW TABLES FROM voiceguard_db;
