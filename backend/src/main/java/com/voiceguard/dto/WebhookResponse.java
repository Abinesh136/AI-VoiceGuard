package com.voiceguard.dto;

import java.time.LocalDateTime;

import com.voiceguard.enums.WebhookDeliveryStatus;

/**
 * Response DTO representing a webhook delivery log entry.
 */
public class WebhookResponse {

    private Long id;
    private String webhookId;
    private String callId;
    private String destinationEndpoint;
    private String httpMethod;
    private String idempotencyKey;
    private boolean idempotentSafeToRetry;
    private Integer httpStatusCode;
    private WebhookDeliveryStatus deliveryStatus;
    private Integer retryCount;
    private LocalDateTime requestTimestamp;
    private LocalDateTime responseTimestamp;
    private String errorDetails;
    private String failureClassification;
    private LocalDateTime createdAt;

    public WebhookResponse() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getWebhookId() {
        return webhookId;
    }

    public void setWebhookId(String webhookId) {
        this.webhookId = webhookId;
    }

    public String getCallId() {
        return callId;
    }

    public void setCallId(String callId) {
        this.callId = callId;
    }

    public String getDestinationEndpoint() {
        return destinationEndpoint;
    }

    public void setDestinationEndpoint(String destinationEndpoint) {
        this.destinationEndpoint = destinationEndpoint;
    }

    public String getHttpMethod() {
        return httpMethod;
    }

    public void setHttpMethod(String httpMethod) {
        this.httpMethod = httpMethod;
    }

    public String getIdempotencyKey() {
        return idempotencyKey;
    }

    public void setIdempotencyKey(String idempotencyKey) {
        this.idempotencyKey = idempotencyKey;
    }

    public boolean isIdempotentSafeToRetry() {
        return idempotentSafeToRetry;
    }

    public void setIdempotentSafeToRetry(boolean idempotentSafeToRetry) {
        this.idempotentSafeToRetry = idempotentSafeToRetry;
    }

    public Integer getHttpStatusCode() {
        return httpStatusCode;
    }

    public void setHttpStatusCode(Integer httpStatusCode) {
        this.httpStatusCode = httpStatusCode;
    }

    public WebhookDeliveryStatus getDeliveryStatus() {
        return deliveryStatus;
    }

    public void setDeliveryStatus(WebhookDeliveryStatus deliveryStatus) {
        this.deliveryStatus = deliveryStatus;
    }

    public Integer getRetryCount() {
        return retryCount;
    }

    public void setRetryCount(Integer retryCount) {
        this.retryCount = retryCount;
    }

    public LocalDateTime getRequestTimestamp() {
        return requestTimestamp;
    }

    public void setRequestTimestamp(LocalDateTime requestTimestamp) {
        this.requestTimestamp = requestTimestamp;
    }

    public LocalDateTime getResponseTimestamp() {
        return responseTimestamp;
    }

    public void setResponseTimestamp(LocalDateTime responseTimestamp) {
        this.responseTimestamp = responseTimestamp;
    }

    public String getErrorDetails() {
        return errorDetails;
    }

    public void setErrorDetails(String errorDetails) {
        this.errorDetails = errorDetails;
    }

    public String getFailureClassification() {
        return failureClassification;
    }

    public void setFailureClassification(String failureClassification) {
        this.failureClassification = failureClassification;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
