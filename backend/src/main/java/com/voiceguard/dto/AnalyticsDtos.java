package com.voiceguard.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * Aggregated component, category, agent, language, trend, and latency analytics DTOs.
 */
public class AnalyticsDtos {

    private AnalyticsDtos() {
    }

    public static class ComponentFailureStat {
        private String component;
        private long failureCount;

        public ComponentFailureStat() {
        }

        public ComponentFailureStat(String component, long failureCount) {
            this.component = component;
            this.failureCount = failureCount;
        }

        public String getComponent() {
            return component;
        }

        public void setComponent(String component) {
            this.component = component;
        }

        public long getFailureCount() {
            return failureCount;
        }

        public void setFailureCount(long failureCount) {
            this.failureCount = failureCount;
        }
    }

    public static class CategoryFailureStat {
        private String category;
        private long failureCount;

        public CategoryFailureStat() {
        }

        public CategoryFailureStat(String category, long failureCount) {
            this.category = category;
            this.failureCount = failureCount;
        }

        public String getCategory() {
            return category;
        }

        public void setCategory(String category) {
            this.category = category;
        }

        public long getFailureCount() {
            return failureCount;
        }

        public void setFailureCount(long failureCount) {
            this.failureCount = failureCount;
        }
    }

    public static class ComponentBreakdownResponse {
        private List<ComponentFailureStat> byComponent;
        private List<CategoryFailureStat> byCategory;
        private List<LanguageFailureStat> byLanguage;

        public ComponentBreakdownResponse() {
        }

        public ComponentBreakdownResponse(
                List<ComponentFailureStat> byComponent,
                List<CategoryFailureStat> byCategory,
                List<LanguageFailureStat> byLanguage) {
            this.byComponent = byComponent;
            this.byCategory = byCategory;
            this.byLanguage = byLanguage;
        }

        public List<ComponentFailureStat> getByComponent() {
            return byComponent;
        }

        public void setByComponent(List<ComponentFailureStat> byComponent) {
            this.byComponent = byComponent;
        }

        public List<CategoryFailureStat> getByCategory() {
            return byCategory;
        }

        public void setByCategory(List<CategoryFailureStat> byCategory) {
            this.byCategory = byCategory;
        }

        public List<LanguageFailureStat> getByLanguage() {
            return byLanguage;
        }

        public void setByLanguage(List<LanguageFailureStat> byLanguage) {
            this.byLanguage = byLanguage;
        }
    }

    public static class TrendPoint {
        private String period;
        private long totalCalls;
        private long successfulCalls;
        private long failedCalls;
        private BigDecimal failureRatePercent;

        public TrendPoint() {
        }

        public TrendPoint(
                String period,
                long totalCalls,
                long successfulCalls,
                long failedCalls,
                BigDecimal failureRatePercent) {
            this.period = period;
            this.totalCalls = totalCalls;
            this.successfulCalls = successfulCalls;
            this.failedCalls = failedCalls;
            this.failureRatePercent = failureRatePercent;
        }

        public String getPeriod() {
            return period;
        }

        public void setPeriod(String period) {
            this.period = period;
        }

        public long getTotalCalls() {
            return totalCalls;
        }

        public void setTotalCalls(long totalCalls) {
            this.totalCalls = totalCalls;
        }

        public long getSuccessfulCalls() {
            return successfulCalls;
        }

        public void setSuccessfulCalls(long successfulCalls) {
            this.successfulCalls = successfulCalls;
        }

        public long getFailedCalls() {
            return failedCalls;
        }

        public void setFailedCalls(long failedCalls) {
            this.failedCalls = failedCalls;
        }

        public BigDecimal getFailureRatePercent() {
            return failureRatePercent;
        }

        public void setFailureRatePercent(BigDecimal failureRatePercent) {
            this.failureRatePercent = failureRatePercent;
        }
    }

    public static class TrendsResponse {
        private List<TrendPoint> dailyTrends;
        private List<TrendPoint> weeklyTrends;

        public TrendsResponse() {
        }

        public TrendsResponse(List<TrendPoint> dailyTrends, List<TrendPoint> weeklyTrends) {
            this.dailyTrends = dailyTrends;
            this.weeklyTrends = weeklyTrends;
        }

        public List<TrendPoint> getDailyTrends() {
            return dailyTrends;
        }

        public void setDailyTrends(List<TrendPoint> dailyTrends) {
            this.dailyTrends = dailyTrends;
        }

        public List<TrendPoint> getWeeklyTrends() {
            return weeklyTrends;
        }

        public void setWeeklyTrends(List<TrendPoint> weeklyTrends) {
            this.weeklyTrends = weeklyTrends;
        }
    }

    public static class AgentCallStat {
        private String agentId;
        private long totalCalls;
        private long successfulCalls;
        private long failedCalls;
        private BigDecimal avgDurationSeconds;
        private BigDecimal avgLatencyMs;
        private BigDecimal failureRatePercent;

        public AgentCallStat() {
        }

        public String getAgentId() {
            return agentId;
        }

        public void setAgentId(String agentId) {
            this.agentId = agentId;
        }

        public long getTotalCalls() {
            return totalCalls;
        }

        public void setTotalCalls(long totalCalls) {
            this.totalCalls = totalCalls;
        }

        public long getSuccessfulCalls() {
            return successfulCalls;
        }

        public void setSuccessfulCalls(long successfulCalls) {
            this.successfulCalls = successfulCalls;
        }

        public long getFailedCalls() {
            return failedCalls;
        }

        public void setFailedCalls(long failedCalls) {
            this.failedCalls = failedCalls;
        }

        public BigDecimal getAvgDurationSeconds() {
            return avgDurationSeconds;
        }

        public void setAvgDurationSeconds(BigDecimal avgDurationSeconds) {
            this.avgDurationSeconds = avgDurationSeconds;
        }

        public BigDecimal getAvgLatencyMs() {
            return avgLatencyMs;
        }

        public void setAvgLatencyMs(BigDecimal avgLatencyMs) {
            this.avgLatencyMs = avgLatencyMs;
        }

        public BigDecimal getFailureRatePercent() {
            return failureRatePercent;
        }

        public void setFailureRatePercent(BigDecimal failureRatePercent) {
            this.failureRatePercent = failureRatePercent;
        }
    }

    public static class LanguageFailureStat {
        private String language;
        private long totalCalls;
        private long failedCalls;
        private BigDecimal failureRatePercent;

        public LanguageFailureStat() {
        }

        public LanguageFailureStat(
                String language,
                long totalCalls,
                long failedCalls,
                BigDecimal failureRatePercent) {
            this.language = language;
            this.totalCalls = totalCalls;
            this.failedCalls = failedCalls;
            this.failureRatePercent = failureRatePercent;
        }

        public String getLanguage() {
            return language;
        }

        public void setLanguage(String language) {
            this.language = language;
        }

        public long getTotalCalls() {
            return totalCalls;
        }

        public void setTotalCalls(long totalCalls) {
            this.totalCalls = totalCalls;
        }

        public long getFailedCalls() {
            return failedCalls;
        }

        public void setFailedCalls(long failedCalls) {
            this.failedCalls = failedCalls;
        }

        public BigDecimal getFailureRatePercent() {
            return failureRatePercent;
        }

        public void setFailureRatePercent(BigDecimal failureRatePercent) {
            this.failureRatePercent = failureRatePercent;
        }
    }

    public static class LatencyAnalyticsResponse {
        private BigDecimal avgCallDurationSeconds;
        private BigDecimal avgTotalLatencyMs;
        private long maxTotalLatencyMs;
        private long highLatencyCallCount;
        private long highLatencyThresholdMs;
        private Map<String, BigDecimal> avgLatencyByComponentMs;
        private List<CallResponse> highLatencyCalls;

        public LatencyAnalyticsResponse() {
        }

        public BigDecimal getAvgCallDurationSeconds() {
            return avgCallDurationSeconds;
        }

        public void setAvgCallDurationSeconds(BigDecimal avgCallDurationSeconds) {
            this.avgCallDurationSeconds = avgCallDurationSeconds;
        }

        public BigDecimal getAvgTotalLatencyMs() {
            return avgTotalLatencyMs;
        }

        public void setAvgTotalLatencyMs(BigDecimal avgTotalLatencyMs) {
            this.avgTotalLatencyMs = avgTotalLatencyMs;
        }

        public long getMaxTotalLatencyMs() {
            return maxTotalLatencyMs;
        }

        public void setMaxTotalLatencyMs(long maxTotalLatencyMs) {
            this.maxTotalLatencyMs = maxTotalLatencyMs;
        }

        public long getHighLatencyCallCount() {
            return highLatencyCallCount;
        }

        public void setHighLatencyCallCount(long highLatencyCallCount) {
            this.highLatencyCallCount = highLatencyCallCount;
        }

        public long getHighLatencyThresholdMs() {
            return highLatencyThresholdMs;
        }

        public void setHighLatencyThresholdMs(long highLatencyThresholdMs) {
            this.highLatencyThresholdMs = highLatencyThresholdMs;
        }

        public Map<String, BigDecimal> getAvgLatencyByComponentMs() {
            return avgLatencyByComponentMs;
        }

        public void setAvgLatencyByComponentMs(Map<String, BigDecimal> avgLatencyByComponentMs) {
            this.avgLatencyByComponentMs = avgLatencyByComponentMs;
        }

        public List<CallResponse> getHighLatencyCalls() {
            return highLatencyCalls;
        }

        public void setHighLatencyCalls(List<CallResponse> highLatencyCalls) {
            this.highLatencyCalls = highLatencyCalls;
        }
    }
}
