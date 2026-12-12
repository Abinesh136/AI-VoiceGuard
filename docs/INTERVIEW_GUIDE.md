# VoiceGuard — Technical Interview Explanation Guide

Prepared for the **Voice AI Analyst Intern** technical interview.

---

## 1. Why VoiceGuard Was Developed
Voice AI platforms orchestrate multiple latency-sensitive services in series: **Telephony → ASR → LLM → TTS → Webhooks**. Traditional HTTP logs only tell you *that* a call failed, not *where* the failure originated. For example, if ASR mishears *"cancel my flight"* as *"book my flight"*, the LLM politely confirms a booking — making it look like an LLM logic bug unless an analyst correlates the reference transcript, ASR confidence events, and chronological timeline. VoiceGuard demonstrates how an analyst builds structured telemetry, automated triage, SQL reporting, and evidence-backed RCA workflows.

---

## 2. Why Java & Spring Boot Were Selected
- **Strong Typing & Enums:** `CallStatus`, `ComponentType`, `FailureCategory`, `Severity`, and `RcaStatus` prevent invalid states at compile time and persist cleanly in MySQL.
- **Layered Architecture & Clean Separation:** Controllers handle HTTP/validation, Services manage `@Transactional` boundaries, Repositories handle JPA ORM, and specialized components (`FailureDetectionEngine`, `RootCauseAnalyzer`, `AnalyticsSqlRepository`) encapsulate domain logic.
- **Production-Ready Ecosystem:** Spring Data JPA, Bean Validation (`@NotBlank`, `@NotNull`, `@PositiveOrZero`), `@RestControllerAdvice` global exception handling, Spring Security RBAC (`ADMIN` / `ANALYST`), and Spring Boot Actuator (`/actuator/health`).

---

## 3. How Call Data & Events Are Collected
- Calls enter via `POST /api/calls`, batch JSON (`POST /api/calls/import/json`), CSV upload (`POST /api/calls/import/csv`), or the `SampleDataGenerator` (`520+` simulated calls).
- Every call links via foreign key (`call_record_id`) to `call_events`, recording component (`ASR`, `LLM`, `TTS`, `TELEPHONY`, `WEBHOOK`), `eventStatus`, `latencyMs`, `errorCode`, `errorMessage`, and `eventTimestamp`.
- Synthetic identifiers (`CUST-SYN-xxxx`) ensure zero customer PII is stored or logged.

---

## 4. How Failures Are Detected (`FailureDetectionEngine`)
- Uses **configurable thresholds** via `VoiceGuardProperties` (`voiceguard.thresholds.*` mapped from `.env`), not hardcoded magic numbers.
- Avoids false positives by inspecting `EventStatus` (`ERROR`, `TIMEOUT`, or `WARNING` with an explicit error/mismatch code), transcript intent divergence / word overlap `< 70%`, `DROPPED` call status, webhook HTTP `>= 400` or timeouts, and stage/total latency thresholds.
- Produces structured `FailureRecord` entries categorized into `ASR_FAILURE`, `LLM_FAILURE`, `TTS_FAILURE`, `TELEPHONY_FAILURE`, `WEBHOOK_FAILURE`, `HIGH_LATENCY`, or `UNKNOWN_FAILURE`.

---

## 5. How SQL Analytics Works (`AnalyticsSqlRepository`)
- Uses optimized native SQL queries with MySQL indexes (`idx_calls_status`, `idx_calls_start_time`, `idx_failures_category`, etc.).
- Demonstrates `CASE` expressions for conditional counts (`SUCCESS` vs `FAILED`/`DROPPED`), `INNER JOIN` + `GROUP BY` + `HAVING` for component failure rankings, `AVG`/`SUM`/`COUNT` for agent & language KPIs, date/week grouping for trends, and subqueries to isolate calls exceeding both the SLA threshold and global average latency.

---

## 6. How Evidence-Based RCA Is Performed (`RootCauseAnalyzer`)
1. Fetches the `CallRecord`, all `CallEvent`s, and `WebhookLog`s.
2. **Sorts events chronologically** by `eventTimestamp`.
3. Checks for **ASR transcript mismatch** first (catching cases where ASR succeeded technically with a `WARNING` and caused downstream LLM confusion).
4. Otherwise locates the **earliest chronological fault event** and treats later errors (e.g., TTS failing after an LLM timeout) as **correlated downstream symptoms**, never as the root cause.
5. Calculates an evidence-weighted **confidence score** (25%–96%), generates corrective recommendations, and keeps `humanVerified = false` until an analyst verifies and marks the report `RESOLVED`.

---

## 7. How Webhook Failures Are Investigated (`WebhookService`)
- Tracks HTTP status codes (`400`, `401/403`, `404`, `500`), timeouts, destination endpoints, and `retryCount`.
- Classifies failures (`HTTP_400_BAD_REQUEST`, `HTTP_401_UNAUTHORIZED`, `HTTP_404_NOT_FOUND`, `HTTP_500_SERVER_ERROR`, `TIMEOUT_ERROR`).
- **Idempotency Safety:** `retryWebhook()` explicitly blocks automatic retries of non-GET (`POST`/`PUT`) webhooks that lack an `idempotencyKey`, preventing duplicate billing/CRM side effects.

---

## 8. Challenges Encountered & How They Were Solved
1. **Spring Security in Slice Tests:** Adding `SecurityConfig` caused `@WebMvcTest` slices to return 401/403 until updated with `@Import(SecurityConfig.class)` and `@WithMockUser` role tests verifying `ADMIN` vs `ANALYST` boundaries.
2. **Separating Suspected vs Confirmed Causes:** Explicitly modeled `suspectedRootCause`, `verifiedRootCause`, and `humanVerified` so automated heuristics never masquerade as human-confirmed conclusions.
3. **Zero Hardcoded Secrets:** Configured `SecurityConfig` and `docker-compose.yml` to require `.env` variables, generating temporary runtime UUID passwords locally if unset.

---

## 9. Future Improvements
- Real-time streaming ingestion via Kafka / WebSockets for live call monitoring.
- Audio SNR & Word Error Rate (WER) scoring for ASR diagnostics.
- JWT / OAuth2 SSO integration and automated Slack/PagerDuty alerting for `CRITICAL` failures.
