package com.voiceguard.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.voiceguard.enums.CallStatus;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

/**
 * Request DTO for registering or updating a simulated Voice AI call record.
 */
public class CallRequest {

    @NotBlank(message = "callId is required")
    private String callId;

    @NotBlank(message = "agentId is required")
    private String agentId;

    @NotBlank(message = "customerRef (synthetic identifier) is required")
    private String customerRef;

    @NotNull(message = "callStatus is required")
    private CallStatus callStatus;

    @NotBlank(message = "language is required")
    private String language;

    @NotNull(message = "durationSeconds is required")
    @PositiveOrZero(message = "durationSeconds must be zero or positive")
    private Integer durationSeconds;

    @NotNull(message = "totalLatencyMs is required")
    @Positive(message = "totalLatencyMs must be positive")
    private Long totalLatencyMs;

    @NotNull(message = "callCost is required")
    @PositiveOrZero(message = "callCost must be zero or positive")
    private BigDecimal callCost;

    @NotNull(message = "callStartTime is required")
    private LocalDateTime callStartTime;

    private LocalDateTime callEndTime;
    private String failureReason;
    private String referenceTranscript;
    private String asrTranscript;
    private String llmResponse;
    private boolean simulated = true;

    public CallRequest() {
    }

    public String getCallId() {
        return callId;
    }

    public void setCallId(String callId) {
        this.callId = callId;
    }

    public String getAgentId() {
        return agentId;
    }

    public void setAgentId(String agentId) {
        this.agentId = agentId;
    }

    public String getCustomerRef() {
        return customerRef;
    }

    public void setCustomerRef(String customerRef) {
        this.customerRef = customerRef;
    }

    public CallStatus getCallStatus() {
        return callStatus;
    }

    public void setCallStatus(CallStatus callStatus) {
        this.callStatus = callStatus;
    }

    public String getLanguage() {
        return language;
    }

    public void setLanguage(String language) {
        this.language = language;
    }

    public Integer getDurationSeconds() {
        return durationSeconds;
    }

    public void setDurationSeconds(Integer durationSeconds) {
        this.durationSeconds = durationSeconds;
    }

    public Long getTotalLatencyMs() {
        return totalLatencyMs;
    }

    public void setTotalLatencyMs(Long totalLatencyMs) {
        this.totalLatencyMs = totalLatencyMs;
    }

    public BigDecimal getCallCost() {
        return callCost;
    }

    public void setCallCost(BigDecimal callCost) {
        this.callCost = callCost;
    }

    public LocalDateTime getCallStartTime() {
        return callStartTime;
    }

    public void setCallStartTime(LocalDateTime callStartTime) {
        this.callStartTime = callStartTime;
    }

    public LocalDateTime getCallEndTime() {
        return callEndTime;
    }

    public void setCallEndTime(LocalDateTime callEndTime) {
        this.callEndTime = callEndTime;
    }

    public String getFailureReason() {
        return failureReason;
    }

    public void setFailureReason(String failureReason) {
        this.failureReason = failureReason;
    }

    public String getReferenceTranscript() {
        return referenceTranscript;
    }

    public void setReferenceTranscript(String referenceTranscript) {
        this.referenceTranscript = referenceTranscript;
    }

    public String getAsrTranscript() {
        return asrTranscript;
    }

    public void setAsrTranscript(String asrTranscript) {
        this.asrTranscript = asrTranscript;
    }

    public String getLlmResponse() {
        return llmResponse;
    }

    public void setLlmResponse(String llmResponse) {
        this.llmResponse = llmResponse;
    }

    public boolean isSimulated() {
        return simulated;
    }

    public void setSimulated(boolean simulated) {
        this.simulated = simulated;
    }
}
