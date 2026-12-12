-- QuickVaani: AI-Powered Multilingual Delivery Communication Application
-- MySQL 8+ Database Schema

CREATE DATABASE IF NOT EXISTS quickvaani_db
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE quickvaani_db;

CREATE TABLE IF NOT EXISTS users (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  name VARCHAR(120) NOT NULL,
  phone VARCHAR(24) NOT NULL UNIQUE,
  role VARCHAR(32) NOT NULL COMMENT 'CUSTOMER, PARTNER, SUPERVISOR',
  preferred_language VARCHAR(16) NOT NULL DEFAULT 'en-IN',
  auto_detect_enabled BOOLEAN NOT NULL DEFAULT TRUE,
  avatar_initials VARCHAR(8),
  rating DOUBLE DEFAULT 4.9,
  vehicle_info VARCHAR(80),
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS orders (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  order_code VARCHAR(32) NOT NULL UNIQUE,
  customer_id BIGINT NOT NULL,
  partner_id BIGINT,
  items_summary TEXT NOT NULL,
  total_amount DECIMAL(10,2) NOT NULL,
  payment_mode VARCHAR(16) NOT NULL COMMENT 'PREPAID, COD',
  cod_amount DECIMAL(10,2) DEFAULT 0.00,
  cod_status VARCHAR(32) DEFAULT 'NOT_APPLICABLE' COMMENT 'NOT_APPLICABLE, PENDING, UPI_LINK_SENT, PTP_SCHEDULED, PAID, DISPUTED',
  status VARCHAR(32) NOT NULL COMMENT 'PLACED, PACKED, OUT_FOR_DELIVERY, ARRIVING, DELIVERED, CANCELLED',
  pickup_address VARCHAR(255) NOT NULL,
  drop_address VARCHAR(255) NOT NULL,
  delivery_otp VARCHAR(8) NOT NULL,
  eta_minutes INT NOT NULL DEFAULT 10,
  distance_km DOUBLE DEFAULT 1.2,
  delivery_instructions VARCHAR(255),
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT fk_orders_customer FOREIGN KEY (customer_id) REFERENCES users(id),
  CONSTRAINT fk_orders_partner FOREIGN KEY (partner_id) REFERENCES users(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS call_sessions (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  session_code VARCHAR(40) NOT NULL UNIQUE,
  order_id BIGINT NOT NULL,
  customer_id BIGINT NOT NULL,
  partner_id BIGINT NOT NULL,
  customer_language VARCHAR(16) NOT NULL,
  partner_language VARCHAR(16) NOT NULL,
  auto_detect_enabled BOOLEAN NOT NULL DEFAULT TRUE,
  status VARCHAR(24) NOT NULL COMMENT 'RINGING, ACTIVE, ENDED, ESCALATED',
  avg_sentiment DOUBLE DEFAULT 0.2,
  risk_level VARCHAR(16) DEFAULT 'LOW' COMMENT 'LOW, MEDIUM, HIGH',
  ai_summary TEXT,
  outcome_tag VARCHAR(40) DEFAULT 'IN_PROGRESS',
  duration_seconds INT DEFAULT 0,
  started_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  ended_at TIMESTAMP NULL,
  CONSTRAINT fk_call_order FOREIGN KEY (order_id) REFERENCES orders(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS call_transcripts (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  call_session_id BIGINT NOT NULL,
  speaker_role VARCHAR(24) NOT NULL COMMENT 'CUSTOMER, PARTNER, AI_AGENT, SUPERVISOR',
  speaker_name VARCHAR(120),
  detected_language VARCHAR(16) NOT NULL,
  original_text TEXT NOT NULL,
  target_language VARCHAR(16) NOT NULL,
  translated_text TEXT NOT NULL,
  english_gloss TEXT,
  sentiment_score DOUBLE DEFAULT 0.0,
  trigger_tags VARCHAR(255),
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_transcript_call FOREIGN KEY (call_session_id) REFERENCES call_sessions(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS quick_messages (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  order_id BIGINT NOT NULL,
  sender_role VARCHAR(24) NOT NULL,
  sender_name VARCHAR(120) NOT NULL,
  source_language VARCHAR(16) NOT NULL,
  original_text TEXT NOT NULL,
  target_language VARCHAR(16) NOT NULL,
  translated_text TEXT NOT NULL,
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_qm_order FOREIGN KEY (order_id) REFERENCES orders(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Reference Test Case 1: Escalation Monitoring (convozen.ai/use-cases/escalation-monitoring)
CREATE TABLE IF NOT EXISTS escalation_alerts (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  order_id BIGINT NOT NULL,
  call_session_id BIGINT,
  order_code VARCHAR(32),
  customer_name VARCHAR(120),
  detected_language VARCHAR(16),
  trigger_type VARCHAR(120) NOT NULL,
  severity VARCHAR(16) NOT NULL COMMENT 'MEDIUM, HIGH, CRITICAL',
  sentiment_score DOUBLE NOT NULL,
  utterance_excerpt TEXT,
  english_excerpt TEXT,
  context_summary TEXT,
  next_best_action TEXT,
  handoff_status VARCHAR(24) NOT NULL DEFAULT 'OPEN' COMMENT 'OPEN, HANDED_OFF, RESOLVED',
  assigned_supervisor VARCHAR(120),
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  resolved_at TIMESTAMP NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Reference Test Case 2: Collections / COD Resolution (convozen.ai/use-cases/collections)
CREATE TABLE IF NOT EXISTS cod_collections (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  order_id BIGINT NOT NULL UNIQUE,
  order_code VARCHAR(32) NOT NULL,
  customer_name VARCHAR(120),
  partner_name VARCHAR(120),
  amount DECIMAL(10,2) NOT NULL,
  payment_status VARCHAR(32) NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING, UPI_LINK_SENT, PTP_SCHEDULED, PAID, DISPUTED',
  upi_link VARCHAR(255),
  ptp_time VARCHAR(80),
  polite_greeting_verified BOOLEAN DEFAULT FALSE,
  amount_disclosed_verified BOOLEAN DEFAULT FALSE,
  upi_or_receipt_offered BOOLEAN DEFAULT FALSE,
  ptp_or_payment_logged BOOLEAN DEFAULT FALSE,
  compliance_violations INT DEFAULT 0,
  compliance_score INT DEFAULT 100,
  dispute_reason VARCHAR(255),
  notes TEXT,
  updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Reference Test Case 3: Inbound Multilingual Support (convozen.ai/use-cases/inbound)
CREATE TABLE IF NOT EXISTS inbound_tickets (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  ticket_code VARCHAR(32) NOT NULL UNIQUE,
  order_code VARCHAR(32),
  customer_name VARCHAR(120) NOT NULL,
  detected_language VARCHAR(16) NOT NULL,
  original_query TEXT NOT NULL,
  english_translation TEXT,
  detected_intent VARCHAR(64) NOT NULL COMMENT 'ORDER_TRACKING, MISSING_ITEM_REFUND, ADDRESS_CHANGE, COD_DISPUTE, DELIVERY_DELAY, GENERAL_FAQ',
  ai_response_english TEXT,
  ai_response_localized TEXT,
  confidence_score DOUBLE DEFAULT 0.92,
  resolution_status VARCHAR(24) NOT NULL COMMENT 'AI_RESOLVED, SMART_ROUTED, ESCALATED',
  routed_team VARCHAR(64),
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
