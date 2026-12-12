package com.voiceguard.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.voiceguard.enums.CallStatus;

/**
 * Response DTO representing a Voice AI call record.
 */
public class CallResponse {

    private Long id;
    private String callId;
    private String agentId;
    private String customerRef;
    private CallStatus callStatus;
    private String language;
    private Integer durationSeconds;
    private Long totalLatencyMs;
    private BigDecimal callCost;
    private LocalDateTime callStartTime;
    private LocalDateTime callEndTime;
    private String failureReason;
    private String referenceTranscript;
    private String asrTranscript;
    private String llmResponse;
    private Double asrConfidence;
    private Double wordErrorRate;
    private Double audioSnrDb;
    private String detectedIntent;
    private boolean simulated;
    private String dataOriginLabel;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public CallResponse() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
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

    public Double getAsrConfidence() {
        return asrConfidence;
    }

    public void setAsrConfidence(Double asrConfidence) {
        this.asrConfidence = asrConfidence;
    }

    public Double getWordErrorRate() {
        return wordErrorRate;
    }

    public void setWordErrorRate(Double wordErrorRate) {
        this.wordErrorRate = wordErrorRate;
    }

    public Double getAudioSnrDb() {
        return audioSnrDb;
    }

    public void setAudioSnrDb(Double audioSnrDb) {
        this.audioSnrDb = audioSnrDb;
    }

    public String getDetectedIntent() {
        return detectedIntent;
    }

    public void setDetectedIntent(String detectedIntent) {
        this.detectedIntent = detectedIntent;
    }

    public boolean isSimulated() {
        return simulated;
    }

    public void setSimulated(boolean simulated) {
        this.simulated = simulated;
    }

    public String getDataOriginLabel() {
        return dataOriginLabel;
    }

    public void setDataOriginLabel(String dataOriginLabel) {
        this.dataOriginLabel = dataOriginLabel;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
