# VoiceGuard — AI Call Failure Detection and Root Cause Analysis System

> **Note on Simulation Scope:** VoiceGuard is a portfolio and technical demonstration project using **simulated call records, pipeline events, and webhook logs**. It is not connected to Bolna's internal production systems and never exposes real customer personal information (PII). Automated failure hypotheses and suspected root causes are explicitly separated from human-verified conclusions.

---

## 1. Problem Statement & Objectives

Voice AI phone agents rely on a multi-stage real-time pipeline: **Telephony → ASR (Speech-to-Text) → LLM (Reasoning) → TTS (Text-to-Speech) → Webhooks (CRM/App Sync)**. When a call degrades or fails, a downstream stage (such as an incorrect LLM reply or aborted TTS audio) is frequently blamed unless an analyst inspects the chronological trace across every component.

**VoiceGuard** solves this by providing:
- Structured ingestion and filtering of call metadata, transcripts, and stage-by-stage events.
- Configurable rule-based failure detection across ASR, LLM, TTS, Telephony, Webhooks, and SLA latency thresholds.
- An **evidence-based Root Cause Analysis (RCA) engine** that orders events chronologically, identifies the earliest upstream fault, correlates downstream symptoms, calculates confidence scores, and tracks human-verified resolution + PDF exports.
- Native MySQL SQL analytics powering a responsive Angular + Chart.js observability dashboard.

---

## 2. Technology Stack

| Layer | Technologies |
| :--- | :--- |
| **Backend** | Java 17, Spring Boot 3.3.4, Spring Web, Spring Data JPA / Hibernate, Spring Validation, Spring Security (HTTP Basic + RBAC), Spring Boot Actuator, OpenPDF (`1.3.43`), Maven |
| **Database** | MySQL 8.0, MySQL Connector/J, H2 (MySQL compatibility mode for automated tests) |
| **Frontend** | Angular 19, TypeScript, Chart.js, HTML5, CSS3, Nginx |
| **Testing & DevOps** | JUnit 5, Mockito, MockMvc, `@DataJpaTest`, `@SpringBootTest`, Postman, Docker & Docker Compose |

---

## 3. Architecture & Package Structure

VoiceGuard follows a layered Spring Boot architecture (`Controller → Service → Repository/SQL → MySQL`):

```text
AI-VoiceGuard/
├── backend/
│   ├── Dockerfile
│   ├── pom.xml
│   └── src/
│       ├── main/java/com/voiceguard/
│       │   ├── VoiceGuardApplication.java
│       │   ├── config/         # SecurityConfig (RBAC + CORS), VoiceGuardProperties
│       │   ├── controller/     # Call, CallEvent, CallStream, LiveCall, Failure, Analytics, Rca, Webhook, Simulation, Auth, System
│       │   ├── service/        # Business logic, live call orchestration & @Transactional services
│       │   ├── speech/         # SpeechProcessingService (WER, SNR, confidence, intent-flip detection)
│       │   ├── repository/     # Spring Data JPA repositories
│       │   ├── analytics/      # Native SQL analytics (AnalyticsSqlRepository, AnalyticsService)
│       │   ├── analyzer/       # Rule-based FailureDetectionEngine
│       │   ├── rca/            # Evidence-based RootCauseAnalyzer
│       │   ├── report/         # PdfReportExporter (OpenPDF)
│       │   ├── entity/         # JPA entities + BaseAuditEntity
│       │   ├── dto/            # Request/Response DTOs & Bean Validation
│       │   ├── enums/          # CallStatus, ComponentType, EventStatus, FailureCategory, RcaStatus, Severity, WebhookDeliveryStatus
│       │   ├── exception/      # GlobalExceptionHandler (@RestControllerAdvice) & custom exceptions
│       │   └── util/           # SampleDataGenerator (520+ simulated calls), CsvCallParser, DtoMapper
│       └── test/java/com/voiceguard/
├── database/
│   ├── 01_init_voiceguard_db.sql
│   ├── 02_create_schema.sql
│   ├── 03_analytics_queries.sql
│   └── sample_calls_import.csv
├── frontend/
│   ├── Dockerfile
│   ├── nginx.conf
│   ├── package.json
│   └── src/
├── postman/
│   └── VoiceGuard.postman_collection.json
├── docs/
│   └── INTERVIEW_GUIDE.md
├── .env.example
└── docker-compose.yml
```

---

## 4. Database Design & ER Diagram

Database name: `voiceguard_db` (6 relational tables with foreign keys, unique constraints, indexes, and audit timestamps).

```mermaid
erDiagram
    CALLS ||--o{ CALL_EVENTS : has
    CALLS ||--o{ WEBHOOK_LOGS : triggers
    CALLS ||--o{ FAILURES : records
    CALLS ||--o{ RCA_REPORTS : investigated_by
    RCA_REPORTS ||--o{ INVESTIGATION_NOTES : contains

    CALLS {
        bigint id PK
        varchar call_id UK
        varchar agent_id
        varchar customer_ref
        varchar call_status
        varchar language
        int duration_seconds
        bigint total_latency_ms
        decimal call_cost
        datetime call_start_time
        boolean is_simulated
    }
    CALL_EVENTS {
        bigint id PK
        varchar event_id UK
        bigint call_record_id FK
        varchar component
        varchar event_type
        varchar event_status
        bigint latency_ms
        varchar error_code
        datetime event_timestamp
    }
    WEBHOOK_LOGS {
        bigint id PK
        varchar webhook_id UK
        bigint call_record_id FK
        varchar destination_endpoint
        varchar http_method
        varchar idempotency_key
        int http_status_code
        varchar delivery_status
        int retry_count
    }
    FAILURES {
        bigint id PK
        varchar failure_id UK
        bigint call_record_id FK
        varchar component
        varchar failure_category
        varchar severity
        varchar investigation_status
    }
    RCA_REPORTS {
        bigint id PK
        varchar report_id UK
        bigint call_record_id FK
        varchar affected_component
        varchar failure_category
        decimal confidence_score
        varchar resolution_status
        boolean human_verified
    }
    INVESTIGATION_NOTES {
        bigint id PK
        bigint rca_report_id FK
        varchar author
        text note_content
        boolean is_verification_note
    }
```

### Key SQL Analytics Queries (`03_analytics_queries.sql` & `AnalyticsSqlRepository.java`)
- **KPI Summary (`CASE`, `COUNT`, `SUM`, `AVG`)**: Calculates total, successful, failed, and dropped calls along with average duration and latency in a single table scan.
- **Component Failures (`INNER JOIN`, `GROUP BY`, `HAVING`)**: Joins `failures` and `calls` to rank failing Voice AI components (`ASR`, `LLM`, `TTS`, `TELEPHONY`, `WEBHOOK`).
- **High-Latency Outliers (Subquery)**: Finds calls exceeding both the configurable SLA threshold (`1500ms`) and the global average latency (`SELECT AVG(total_latency_ms) FROM calls`).

---

## 5. REST API Reference

All `/api/**` endpoints (except `/api/system/health`) require HTTP Basic Authentication (`ADMIN` or `ANALYST` role). Simulation endpoints (`/api/simulation/**`), call updates (`PUT /api/calls/**`), and batch imports (`POST /api/calls/import/**`) require `ADMIN`.

| Module | Method & Endpoint | Description |
| :--- | :--- | :--- |
| **System / Auth** | `GET /api/system/health`, `GET /actuator/health`, `GET /api/auth/me` | Health status, DB check, current user/roles |
| **Calls** | `POST /api/calls`, `GET /api/calls`, `GET /api/calls/{callId}`, `GET /api/calls/failed`, `GET /api/calls/status/{status}`, `PUT /api/calls/{callId}` | Call CRUD, search, multi-filter pagination & sorting |
| **Import** | `POST /api/calls/import/json`, `POST /api/calls/import/csv` | Batch import simulated calls (ADMIN) |
| **Events** | `POST /api/events`, `GET /api/events/call/{callId}` | Log and retrieve chronological component events |
| **Live Calls** | `POST /api/live-calls/start`, `POST /api/live-calls/{callId}/utterance`, `POST /api/live-calls/{callId}/end`, `GET /api/live-calls/active` | Interactive live call lifecycle, speech processing (WER/SNR/confidence/intent), live failure detection & instant RCA |
| **Live Stream** | `GET /api/stream/events` | Real-time Server-Sent Events (SSE) stream of pipeline telemetry, failure alerts & RCA hypotheses |
| **Failures** | `POST /api/failures/detect/{callId}`, `GET /api/failures`, `GET /api/failures/{id}`, `GET /api/failures/component/{component}` | Rule-based failure detection & filtering |
| **Analytics** | `GET /api/analytics/summary`, `/components`, `/trends`, `/agents`, `/latency` | Native SQL KPIs, trends, agent & latency stats |
| **RCA & PDF** | `POST /api/rca/analyze/{callId}`, `GET /api/rca/reports`, `GET /api/rca/reports/{callId}`, `PUT /api/rca/reports/{reportId}/status`, `POST /api/rca/reports/{reportId}/notes`, `GET /api/rca/reports/{reportId}/pdf` | Evidence-based RCA, human verification, notes, PDF export |
| **Webhooks** | `POST /api/webhooks`, `GET /api/webhooks`, `GET /api/webhooks/failed`, `GET /api/webhooks/summary`, `POST /api/webhooks/{webhookId}/retry` | Webhook monitoring & idempotency-safe retry |
| **Simulation** | `GET /api/simulation/scenarios`, `POST /api/simulation/seed`, `POST /api/simulation/inject-failure` | Seed 520+ calls & inject failure scenarios (ADMIN) |

---

## 6. Running the Application

### Option A: Docker Compose (Recommended)
1. Copy `.env.example` to `.env` and fill in your local passwords (never commit `.env`):
   ```powershell
   Copy-Item .env.example .env
   ```
2. Build and start MySQL 8, Spring Boot Backend, and Angular Dashboard:
   ```powershell
   docker compose up --build
   ```
3. Open:
   - **Frontend Dashboard:** `http://localhost:3000`
   - **Backend API / Health:** `http://localhost:8080/api/system/health`

### Option B: Local Development (Without Docker)
1. Run [`01_init_voiceguard_db.sql`](database/01_init_voiceguard_db.sql) and [`02_create_schema.sql`](database/02_create_schema.sql) in MySQL 8.
2. Set environment variables in PowerShell and run the backend:
   ```powershell
   $env:DB_USERNAME="voiceguard_user"
   $env:DB_PASSWORD="your_local_db_password"
   $env:ADMIN_PASSWORD="your_admin_password"
   $env:ANALYST_PASSWORD="your_analyst_password"
   cd backend
   mvn spring-boot:run
   ```
   *(If `ADMIN_PASSWORD` / `ANALYST_PASSWORD` are omitted locally, `SecurityConfig` generates temporary UUID passwords and prints them in the startup log.)*
3. Start the Angular frontend in a second terminal:
   ```powershell
   cd frontend
   npm install
   npm start
   ```
   Open `http://localhost:4200`.

---

## 7. Testing

Run the automated backend test suite (50 unit, repository, speech processing, live call, security/MockMvc, SSE streaming, and end-to-end simulation tests using H2 in MySQL mode):
```powershell
cd backend
mvn clean test
```
Import `postman/VoiceGuard.postman_collection.json` into Postman to test all REST APIs, validation errors (`400`), missing resources (`404`), and role-based access (`401`/`403`).

---

## 8. Example RCA Investigation (`ASR_MISMATCH`)

1. **Customer Audio (Reference):** `"I want to cancel my flight."`
2. **Generated ASR Transcript:** `"I want to book my flight."` (ASR event logged `WARNING` with `ASR_LOW_CONFIDENCE_MISMATCH`)
3. **Downstream LLM Response:** `"Your flight booking is confirmed."` (`SUCCESS`)
4. **VoiceGuard RCA Result:**
   - **Affected Component:** `ASR` (`ASR_FAILURE`, Confidence `95.00%`)
   - **Suspected Root Cause:** Automated hypothesis points to ASR intent misrecognition — **explicitly marking the LLM output as a downstream reaction, NOT an LLM root cause.**
   - **Analyst Verification:** Analyst inspects the audio/transcript evidence, adds a verification note, sets `resolutionStatus = RESOLVED` with `humanVerified = true`, and exports the PDF report.

---

## 9. Known Limitations & Future Enhancements

- **Current Limitations:** Uses simulated call records and rule-based thresholds rather than live SIP/WebRTC audio streams; authentication uses HTTP Basic with in-memory users configured via environment variables.
- **Future Enhancements:** JWT/OAuth2 authentication, live SIP/WebRTC audio ingestion, Word Error Rate (WER) calculation against audio SNR telemetry, and automated Slack/PagerDuty alerting for critical incidents.
