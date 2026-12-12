package com.voiceguard.dto;

import java.math.BigDecimal;

/**
 * Top-level KPI summary returned by GET /api/analytics/summary.
 */
public class AnalyticsSummaryResponse {

    private long totalCalls;
    private long successfulCalls;
    private long failedCalls;
    private long droppedCalls;
    private BigDecimal successPercentage;
    private BigDecimal failurePercentage;
    private BigDecimal averageCallDurationSeconds;
    private BigDecimal averageLatencyMs;
    private long highLatencyCalls;
    private long webhookFailureCount;
    private long openIncidents;
    private String topFailureCategory;
    private String dataOriginLabel = "SIMULATED_DATA";

    public AnalyticsSummaryResponse() {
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

    public long getDroppedCalls() {
        return droppedCalls;
    }

    public void setDroppedCalls(long droppedCalls) {
        this.droppedCalls = droppedCalls;
    }

    public BigDecimal getSuccessPercentage() {
        return successPercentage;
    }

    public void setSuccessPercentage(BigDecimal successPercentage) {
        this.successPercentage = successPercentage;
    }

    public BigDecimal getFailurePercentage() {
        return failurePercentage;
    }

    public void setFailurePercentage(BigDecimal failurePercentage) {
        this.failurePercentage = failurePercentage;
    }

    public BigDecimal getAverageCallDurationSeconds() {
        return averageCallDurationSeconds;
    }

    public void setAverageCallDurationSeconds(BigDecimal averageCallDurationSeconds) {
        this.averageCallDurationSeconds = averageCallDurationSeconds;
    }

    public BigDecimal getAverageLatencyMs() {
        return averageLatencyMs;
    }

    public void setAverageLatencyMs(BigDecimal averageLatencyMs) {
        this.averageLatencyMs = averageLatencyMs;
    }

    public long getHighLatencyCalls() {
        return highLatencyCalls;
    }

    public void setHighLatencyCalls(long highLatencyCalls) {
        this.highLatencyCalls = highLatencyCalls;
    }

    public long getWebhookFailureCount() {
        return webhookFailureCount;
    }

    public void setWebhookFailureCount(long webhookFailureCount) {
        this.webhookFailureCount = webhookFailureCount;
    }

    public long getOpenIncidents() {
        return openIncidents;
    }

    public void setOpenIncidents(long openIncidents) {
        this.openIncidents = openIncidents;
    }

    public String getTopFailureCategory() {
        return topFailureCategory;
    }

    public void setTopFailureCategory(String topFailureCategory) {
        this.topFailureCategory = topFailureCategory;
    }

    public String getDataOriginLabel() {
        return dataOriginLabel;
    }

    public void setDataOriginLabel(String dataOriginLabel) {
        this.dataOriginLabel = dataOriginLabel;
    }
}
