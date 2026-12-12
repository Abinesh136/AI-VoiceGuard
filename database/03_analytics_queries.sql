-- ============================================================================
-- VoiceGuard Phase 5: SQL Analytics Reference Queries
-- Demonstrates SELECT, WHERE, GROUP BY, HAVING, ORDER BY, COUNT, SUM, AVG,
-- JOIN, CASE, and Subqueries on voiceguard_db.
-- ============================================================================

USE voiceguard_db;

-- 1. Overall Call Summary KPIs (Success vs Failure Rate, Avg Duration, Avg Latency)
SELECT
    COUNT(*) AS total_calls,
    SUM(CASE WHEN call_status = 'SUCCESS' THEN 1 ELSE 0 END) AS successful_calls,
    SUM(CASE WHEN call_status IN ('FAILED', 'DROPPED') THEN 1 ELSE 0 END) AS failed_calls,
    ROUND(SUM(CASE WHEN call_status = 'SUCCESS' THEN 1 ELSE 0 END) * 100.0 / NULLIF(COUNT(*), 0), 2) AS success_rate_pct,
    ROUND(AVG(duration_seconds), 2) AS avg_duration_sec,
    ROUND(AVG(total_latency_ms), 2) AS avg_latency_ms
FROM calls;

-- 2. Component-wise Failure Counts using INNER JOIN and HAVING
SELECT
    f.component,
    COUNT(*) AS failure_count
FROM failures f
INNER JOIN calls c ON c.id = f.call_record_id
GROUP BY f.component
HAVING COUNT(*) > 0
ORDER BY failure_count DESC;

-- 3. Agent-wise Call Performance Statistics
SELECT
    agent_id,
    COUNT(*) AS total_calls,
    SUM(CASE WHEN call_status = 'SUCCESS' THEN 1 ELSE 0 END) AS successful_calls,
    SUM(CASE WHEN call_status IN ('FAILED', 'DROPPED') THEN 1 ELSE 0 END) AS failed_calls,
    ROUND(AVG(duration_seconds), 2) AS avg_duration_sec,
    ROUND(AVG(total_latency_ms), 2) AS avg_latency_ms
FROM calls
GROUP BY agent_id
HAVING COUNT(*) > 0
ORDER BY failed_calls DESC;

-- 4. Language-wise Failure Statistics
SELECT
    language,
    COUNT(*) AS total_calls,
    SUM(CASE WHEN call_status IN ('FAILED', 'DROPPED') THEN 1 ELSE 0 END) AS failed_calls,
    ROUND(SUM(CASE WHEN call_status IN ('FAILED', 'DROPPED') THEN 1 ELSE 0 END) * 100.0 / NULLIF(COUNT(*), 0), 2) AS failure_rate_pct
FROM calls
GROUP BY language
HAVING COUNT(*) > 0
ORDER BY failure_rate_pct DESC;

-- 5. Daily Failure Trends
SELECT
    CAST(call_start_time AS DATE) AS call_date,
    COUNT(*) AS total_calls,
    SUM(CASE WHEN call_status IN ('FAILED', 'DROPPED') THEN 1 ELSE 0 END) AS failed_calls
FROM calls
GROUP BY CAST(call_start_time AS DATE)
ORDER BY call_date ASC;

-- 6. High-Latency Calls Above Threshold AND Global Average (Subquery)
SELECT
    c.call_id,
    c.agent_id,
    c.language,
    c.total_latency_ms,
    c.call_status
FROM calls c
WHERE c.total_latency_ms > 1500
  AND c.total_latency_ms >= (SELECT AVG(total_latency_ms) FROM calls)
ORDER BY c.total_latency_ms DESC
LIMIT 20;

-- 7. Most Frequently Occurring Error Categories
SELECT
    failure_category,
    COUNT(*) AS occurrences
FROM failures
GROUP BY failure_category
HAVING COUNT(*) > 0
ORDER BY occurrences DESC;
