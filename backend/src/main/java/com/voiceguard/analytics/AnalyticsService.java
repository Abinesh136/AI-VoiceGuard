package com.voiceguard.analytics;

import static com.voiceguard.analytics.AnalyticsSqlRepository.toBigDecimal;
import static com.voiceguard.analytics.AnalyticsSqlRepository.toLong;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.voiceguard.config.VoiceGuardProperties;
import com.voiceguard.dto.AnalyticsDtos.AgentCallStat;
import com.voiceguard.dto.AnalyticsDtos.CategoryFailureStat;
import com.voiceguard.dto.AnalyticsDtos.ComponentBreakdownResponse;
import com.voiceguard.dto.AnalyticsDtos.ComponentFailureStat;
import com.voiceguard.dto.AnalyticsDtos.LanguageFailureStat;
import com.voiceguard.dto.AnalyticsDtos.LatencyAnalyticsResponse;
import com.voiceguard.dto.AnalyticsDtos.TrendPoint;
import com.voiceguard.dto.AnalyticsDtos.TrendsResponse;
import com.voiceguard.dto.AnalyticsSummaryResponse;
import com.voiceguard.dto.CallResponse;
import com.voiceguard.repository.CallRecordRepository;
import com.voiceguard.util.DtoMapper;

/**
 * Service building dashboard KPIs, trends, agent statistics, and latency analytics (Module 4).
 */
@Service
public class AnalyticsService {

    private final AnalyticsSqlRepository sqlRepository;
    private final CallRecordRepository callRecordRepository;
    private final VoiceGuardProperties properties;

    public AnalyticsService(
            AnalyticsSqlRepository sqlRepository,
            CallRecordRepository callRecordRepository,
            VoiceGuardProperties properties) {
        this.sqlRepository = sqlRepository;
        this.callRecordRepository = callRecordRepository;
        this.properties = properties;
    }

    @Transactional(readOnly = true)
    public AnalyticsSummaryResponse getSummary() {
        Object[] row = sqlRepository.fetchCallSummaryRow();
        long total = toLong(row[0]);
        long success = toLong(row[1]);
        long failed = toLong(row[2]);
        long dropped = toLong(row[3]);
        long unsuccessful = failed + dropped;

        long thresholdMs = properties.getThresholds().getHighLatencyMs();
        List<Object[]> categories = sqlRepository.fetchCategoryFailureCounts();
        String topCategory = categories.isEmpty() ? "NONE" : String.valueOf(categories.get(0)[0]);

        AnalyticsSummaryResponse response = new AnalyticsSummaryResponse();
        response.setTotalCalls(total);
        response.setSuccessfulCalls(success);
        response.setFailedCalls(unsuccessful);
        response.setDroppedCalls(dropped);
        response.setSuccessPercentage(calculatePercent(success, total));
        response.setFailurePercentage(calculatePercent(unsuccessful, total));
        response.setAverageCallDurationSeconds(toBigDecimal(row[4], 2));
        response.setAverageLatencyMs(toBigDecimal(row[5], 2));
        response.setHighLatencyCalls(sqlRepository.countHighLatencyCalls(thresholdMs));
        response.setWebhookFailureCount(sqlRepository.countWebhookFailures());
        response.setOpenIncidents(sqlRepository.countOpenIncidents());
        response.setTopFailureCategory(topCategory);
        response.setDataOriginLabel("SIMULATED_DATA");
        return response;
    }

    @Transactional(readOnly = true)
    public ComponentBreakdownResponse getComponentBreakdown() {
        List<ComponentFailureStat> byComponent = sqlRepository.fetchComponentFailureCounts().stream()
                .map(r -> new ComponentFailureStat(String.valueOf(r[0]), toLong(r[1])))
                .toList();

        List<CategoryFailureStat> byCategory = sqlRepository.fetchCategoryFailureCounts().stream()
                .map(r -> new CategoryFailureStat(String.valueOf(r[0]), toLong(r[1])))
                .toList();

        List<LanguageFailureStat> byLanguage = sqlRepository.fetchLanguageFailureStats().stream()
                .map(r -> {
                    long total = toLong(r[1]);
                    long failed = toLong(r[2]);
                    return new LanguageFailureStat(
                            String.valueOf(r[0]),
                            total,
                            failed,
                            calculatePercent(failed, total));
                })
                .toList();

        return new ComponentBreakdownResponse(byComponent, byCategory, byLanguage);
    }

    @Transactional(readOnly = true)
    public TrendsResponse getTrends() {
        List<TrendPoint> daily = sqlRepository.fetchDailyTrends().stream()
                .map(r -> {
                    long total = toLong(r[1]);
                    long success = toLong(r[2]);
                    long failed = toLong(r[3]);
                    return new TrendPoint(
                            String.valueOf(r[0]),
                            total,
                            success,
                            failed,
                            calculatePercent(failed, total));
                })
                .toList();

        List<TrendPoint> weekly = sqlRepository.fetchWeeklyTrends().stream()
                .map(r -> {
                    String label = r[0] + "-W" + String.format("%02d", toLong(r[1]));
                    long total = toLong(r[2]);
                    long success = toLong(r[3]);
                    long failed = toLong(r[4]);
                    return new TrendPoint(label, total, success, failed, calculatePercent(failed, total));
                })
                .toList();

        return new TrendsResponse(daily, weekly);
    }

    @Transactional(readOnly = true)
    public List<AgentCallStat> getAgentStats() {
        List<AgentCallStat> stats = new ArrayList<>();
        for (Object[] r : sqlRepository.fetchAgentStats()) {
            long total = toLong(r[1]);
            long success = toLong(r[2]);
            long failed = toLong(r[3]);

            AgentCallStat stat = new AgentCallStat();
            stat.setAgentId(String.valueOf(r[0]));
            stat.setTotalCalls(total);
            stat.setSuccessfulCalls(success);
            stat.setFailedCalls(failed);
            stat.setAvgDurationSeconds(toBigDecimal(r[4], 2));
            stat.setAvgLatencyMs(toBigDecimal(r[5], 2));
            stat.setFailureRatePercent(calculatePercent(failed, total));
            stats.add(stat);
        }
        return stats;
    }

    @Transactional(readOnly = true)
    public LatencyAnalyticsResponse getLatencyAnalytics() {
        Object[] row = sqlRepository.fetchCallSummaryRow();
        long thresholdMs = properties.getThresholds().getHighLatencyMs();

        Map<String, BigDecimal> byComponent = new LinkedHashMap<>();
        for (Object[] r : sqlRepository.fetchAverageLatencyByComponent()) {
            byComponent.put(String.valueOf(r[0]), toBigDecimal(r[1], 2));
        }

        List<String> topCallIds = sqlRepository.fetchHighLatencyCallIdsAboveThresholdAndGlobalAvg(thresholdMs, 15);
        List<CallResponse> highLatencyCalls = new ArrayList<>();
        for (String callId : topCallIds) {
            callRecordRepository.findByCallId(callId)
                    .map(DtoMapper::toCallResponse)
                    .ifPresent(highLatencyCalls::add);
        }

        LatencyAnalyticsResponse response = new LatencyAnalyticsResponse();
        response.setAvgCallDurationSeconds(toBigDecimal(row[4], 2));
        response.setAvgTotalLatencyMs(toBigDecimal(row[5], 2));
        response.setMaxTotalLatencyMs(toLong(row[6]));
        response.setHighLatencyCallCount(sqlRepository.countHighLatencyCalls(thresholdMs));
        response.setHighLatencyThresholdMs(thresholdMs);
        response.setAvgLatencyByComponentMs(byComponent);
        response.setHighLatencyCalls(highLatencyCalls);
        return response;
    }

    private BigDecimal calculatePercent(long part, long total) {
        if (total == 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return BigDecimal.valueOf(part * 100.0 / total).setScale(2, RoundingMode.HALF_UP);
    }
}
