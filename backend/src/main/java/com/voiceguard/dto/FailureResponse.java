package com.voiceguard.dto;

import java.time.LocalDateTime;

import com.voiceguard.enums.ComponentType;
import com.voiceguard.enums.FailureCategory;
import com.voiceguard.enums.RcaStatus;
import com.voiceguard.enums.Severity;

/**
 * Response DTO representing a detected failure record.
 */
public class FailureResponse {

    private Long id;
    private String failureId;
    private String callId;
    private ComponentType component;
    private FailureCategory failureCategory;
    private Severity severity;
    private String errorDescription;
    private boolean automatedDetection;
    private LocalDateTime detectionTimestamp;
    private RcaStatus investigationStatus;
    private LocalDateTime createdAt;

    public FailureResponse() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getFailureId() {
        return failureId;
    }

    public void setFailureId(String failureId) {
        this.failureId = failureId;
    }

    public String getCallId() {
        return callId;
    }

    public void setCallId(String callId) {
        this.callId = callId;
    }

    public ComponentType getComponent() {
        return component;
    }

    public void setComponent(ComponentType component) {
        this.component = component;
    }

    public FailureCategory getFailureCategory() {
        return failureCategory;
    }

    public void setFailureCategory(FailureCategory failureCategory) {
        this.failureCategory = failureCategory;
    }

    public Severity getSeverity() {
        return severity;
    }

    public void setSeverity(Severity severity) {
        this.severity = severity;
    }

    public String getErrorDescription() {
        return errorDescription;
    }

    public void setErrorDescription(String errorDescription) {
        this.errorDescription = errorDescription;
    }

    public boolean isAutomatedDetection() {
        return automatedDetection;
    }

    public void setAutomatedDetection(boolean automatedDetection) {
        this.automatedDetection = automatedDetection;
    }

    public LocalDateTime getDetectionTimestamp() {
        return detectionTimestamp;
    }

    public void setDetectionTimestamp(LocalDateTime detectionTimestamp) {
        this.detectionTimestamp = detectionTimestamp;
    }

    public RcaStatus getInvestigationStatus() {
        return investigationStatus;
    }

    public void setInvestigationStatus(RcaStatus investigationStatus) {
        this.investigationStatus = investigationStatus;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
