package com.voiceguard.analytics;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.stereotype.Repository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

/**
 * Native SQL analytics repository executing optimized aggregation queries
 * (JOIN, GROUP BY, HAVING, CASE, COUNT, SUM, AVG, and subqueries).
 */
@Repository
public class AnalyticsSqlRepository {

    @PersistenceContext
    private EntityManager entityManager;

    public Object[] fetchCallSummaryRow() {
        String sql = """
                SELECT
                    COUNT(*) AS total_calls,
                    COALESCE(SUM(CASE WHEN call_status = 'SUCCESS' THEN 1 ELSE 0 END), 0) AS success_calls,
                    COALESCE(SUM(CASE WHEN call_status = 'FAILED' THEN 1 ELSE 0 END), 0) AS failed_calls,
                    COALESCE(SUM(CASE WHEN call_status = 'DROPPED' THEN 1 ELSE 0 END), 0) AS dropped_calls,
                    COALESCE(AVG(duration_seconds), 0) AS avg_duration,
                    COALESCE(AVG(total_latency_ms), 0) AS avg_latency,
                    COALESCE(MAX(total_latency_ms), 0) AS max_latency
                FROM calls
                """;
        return (Object[]) entityManager.createNativeQuery(sql).getSingleResult();
    }

    public long countHighLatencyCalls(long thresholdMs) {
        String sql = "SELECT COUNT(*) FROM calls WHERE total_latency_ms > :threshold";
        Number count = (Number) entityManager.createNativeQuery(sql)
                .setParameter("threshold", thresholdMs)
                .getSingleResult();
        return count.longValue();
    }

    public long countWebhookFailures() {
        String sql = """
                SELECT COUNT(*)
                FROM webhook_logs
                WHERE delivery_status IN ('FAILED', 'TIMEOUT')
                   OR (http_status_code IS NOT NULL AND http_status_code >= 400)
                """;
        Number count = (Number) entityManager.createNativeQuery(sql).getSingleResult();
        return count.longValue();
    }

    public long countOpenIncidents() {
        String sql = """
                SELECT COUNT(*)
                FROM failures
                WHERE investigation_status IN ('OPEN', 'UNDER_INVESTIGATION')
                """;
        Number count = (Number) entityManager.createNativeQuery(sql).getSingleResult();
        return count.longValue();
    }

    @SuppressWarnings("unchecked")
    public List<Object[]> fetchComponentFailureCounts() {
        String sql = """
                SELECT f.component, COUNT(*) AS failure_count
                FROM failures f
                JOIN calls c ON c.id = f.call_record_id
                GROUP BY f.component
                HAVING COUNT(*) > 0
                ORDER BY failure_count DESC
                """;
        return entityManager.createNativeQuery(sql).getResultList();
    }

    @SuppressWarnings("unchecked")
    public List<Object[]> fetchCategoryFailureCounts() {
        String sql = """
                SELECT failure_category, COUNT(*) AS failure_count
                FROM failures
                GROUP BY failure_category
                HAVING COUNT(*) > 0
                ORDER BY failure_count DESC
                """;
        return entityManager.createNativeQuery(sql).getResultList();
    }

    @SuppressWarnings("unchecked")
    public List<Object[]> fetchLanguageFailureStats() {
        String sql = """
                SELECT
                    language,
                    COUNT(*) AS total_calls,
                    COALESCE(SUM(CASE WHEN call_status IN ('FAILED', 'DROPPED') THEN 1 ELSE 0 END), 0) AS failed_calls
                FROM calls
                GROUP BY language
                HAVING COUNT(*) > 0
                ORDER BY failed_calls DESC, total_calls DESC
                """;
        return entityManager.createNativeQuery(sql).getResultList();
    }

    @SuppressWarnings("unchecked")
    public List<Object[]> fetchAgentStats() {
        String sql = """
                SELECT
                    agent_id,
                    COUNT(*) AS total_calls,
                    COALESCE(SUM(CASE WHEN call_status = 'SUCCESS' THEN 1 ELSE 0 END), 0) AS success_calls,
                    COALESCE(SUM(CASE WHEN call_status IN ('FAILED', 'DROPPED') THEN 1 ELSE 0 END), 0) AS failed_calls,
                    COALESCE(AVG(duration_seconds), 0) AS avg_duration,
                    COALESCE(AVG(total_latency_ms), 0) AS avg_latency
                FROM calls
                GROUP BY agent_id
                HAVING COUNT(*) > 0
                ORDER BY total_calls DESC
                """;
        return entityManager.createNativeQuery(sql).getResultList();
    }

    @SuppressWarnings("unchecked")
    public List<Object[]> fetchDailyTrends() {
        String sql = """
                SELECT
                    CAST(call_start_time AS DATE) AS call_day,
                    COUNT(*) AS total_calls,
                    COALESCE(SUM(CASE WHEN call_status = 'SUCCESS' THEN 1 ELSE 0 END), 0) AS success_calls,
                    COALESCE(SUM(CASE WHEN call_status IN ('FAILED', 'DROPPED') THEN 1 ELSE 0 END), 0) AS failed_calls
                FROM calls
                GROUP BY CAST(call_start_time AS DATE)
                ORDER BY call_day ASC
                """;
        return entityManager.createNativeQuery(sql).getResultList();
    }

    @SuppressWarnings("unchecked")
    public List<Object[]> fetchWeeklyTrends() {
        String sql = """
                SELECT
                    YEAR(call_start_time) AS yr,
                    WEEK(call_start_time) AS wk,
                    COUNT(*) AS total_calls,
                    COALESCE(SUM(CASE WHEN call_status = 'SUCCESS' THEN 1 ELSE 0 END), 0) AS success_calls,
                    COALESCE(SUM(CASE WHEN call_status IN ('FAILED', 'DROPPED') THEN 1 ELSE 0 END), 0) AS failed_calls
                FROM calls
                GROUP BY YEAR(call_start_time), WEEK(call_start_time)
                ORDER BY yr ASC, wk ASC
                """;
        return entityManager.createNativeQuery(sql).getResultList();
    }

    @SuppressWarnings("unchecked")
    public List<Object[]> fetchAverageLatencyByComponent() {
        String sql = """
                SELECT component, COALESCE(AVG(latency_ms), 0) AS avg_latency
                FROM call_events
                GROUP BY component
                ORDER BY avg_latency DESC
                """;
        return entityManager.createNativeQuery(sql).getResultList();
    }

    @SuppressWarnings("unchecked")
    public List<String> fetchHighLatencyCallIdsAboveThresholdAndGlobalAvg(long thresholdMs, int limit) {
        String sql = """
                SELECT c.call_id
                FROM calls c
                WHERE c.total_latency_ms > :threshold
                  AND c.total_latency_ms >= (SELECT COALESCE(AVG(total_latency_ms), 0) FROM calls)
                ORDER BY c.total_latency_ms DESC
                """;
        return entityManager.createNativeQuery(sql)
                .setParameter("threshold", thresholdMs)
                .setMaxResults(limit)
                .getResultList();
    }

    public static BigDecimal toBigDecimal(Object val, int scale) {
        if (val == null) {
            return BigDecimal.ZERO;
        }
        return new BigDecimal(val.toString()).setScale(scale, java.math.RoundingMode.HALF_UP);
    }

    public static long toLong(Object val) {
        if (val == null) {
            return 0L;
        }
        return ((Number) val).longValue();
    }
}
