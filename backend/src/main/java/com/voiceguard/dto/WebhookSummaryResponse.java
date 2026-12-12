package com.voiceguard.dto;

import java.util.List;
import java.util.Map;

/**
 * Aggregated webhook monitoring summary for the analytics dashboard.
 */
public class WebhookSummaryResponse {

    private long totalDeliveries;
    private long successfulDeliveries;
    private long failedDeliveries;
    private long timeoutDeliveries;
    private long totalRetryAttempts;
    private long repeatedFailureCount;
    private Map<String, Long> httpStatusDistribution;
    private List<EndpointFailureStat> failedEndpoints;

    public WebhookSummaryResponse() {
    }

    public long getTotalDeliveries() {
        return totalDeliveries;
    }

    public void setTotalDeliveries(long totalDeliveries) {
        this.totalDeliveries = totalDeliveries;
    }

    public long getSuccessfulDeliveries() {
        return successfulDeliveries;
    }

    public void setSuccessfulDeliveries(long successfulDeliveries) {
        this.successfulDeliveries = successfulDeliveries;
    }

    public long getFailedDeliveries() {
        return failedDeliveries;
    }

    public void setFailedDeliveries(long failedDeliveries) {
        this.failedDeliveries = failedDeliveries;
    }

    public long getTimeoutDeliveries() {
        return timeoutDeliveries;
    }

    public void setTimeoutDeliveries(long timeoutDeliveries) {
        this.timeoutDeliveries = timeoutDeliveries;
    }

    public long getTotalRetryAttempts() {
        return totalRetryAttempts;
    }

    public void setTotalRetryAttempts(long totalRetryAttempts) {
        this.totalRetryAttempts = totalRetryAttempts;
    }

    public long getRepeatedFailureCount() {
        return repeatedFailureCount;
    }

    public void setRepeatedFailureCount(long repeatedFailureCount) {
        this.repeatedFailureCount = repeatedFailureCount;
    }

    public Map<String, Long> getHttpStatusDistribution() {
        return httpStatusDistribution;
    }

    public void setHttpStatusDistribution(Map<String, Long> httpStatusDistribution) {
        this.httpStatusDistribution = httpStatusDistribution;
    }

    public List<EndpointFailureStat> getFailedEndpoints() {
        return failedEndpoints;
    }

    public void setFailedEndpoints(List<EndpointFailureStat> failedEndpoints) {
        this.failedEndpoints = failedEndpoints;
    }

    public static class EndpointFailureStat {
        private String endpoint;
        private long failureCount;
        private long totalRetries;

        public EndpointFailureStat() {
        }

        public EndpointFailureStat(String endpoint, long failureCount, long totalRetries) {
            this.endpoint = endpoint;
            this.failureCount = failureCount;
            this.totalRetries = totalRetries;
        }

        public String getEndpoint() {
            return endpoint;
        }

        public void setEndpoint(String endpoint) {
            this.endpoint = endpoint;
        }

        public long getFailureCount() {
            return failureCount;
        }

        public void setFailureCount(long failureCount) {
            this.failureCount = failureCount;
        }

        public long getTotalRetries() {
            return totalRetries;
        }

        public void setTotalRetries(long totalRetries) {
            this.totalRetries = totalRetries;
        }
    }
}
