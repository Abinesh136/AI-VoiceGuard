package com.voiceguard.entity;

import java.time.LocalDateTime;

import com.voiceguard.enums.ComponentType;
import com.voiceguard.enums.FailureCategory;
import com.voiceguard.enums.RcaStatus;
import com.voiceguard.enums.Severity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * JPA entity representing a failure classified by the Failure Detection Engine.
 */
@Entity
@Table(
    name = "failures",
    indexes = {
        @Index(name = "idx_failures_call_record_id", columnList = "call_record_id"),
        @Index(name = "idx_failures_component", columnList = "component"),
        @Index(name = "idx_failures_category", columnList = "failure_category"),
        @Index(name = "idx_failures_status", columnList = "investigation_status"),
        @Index(name = "idx_failures_detection_time", columnList = "detection_timestamp")
    }
)
public class FailureRecord extends BaseAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "failure_id", nullable = false, unique = true, length = 64)
    private String failureId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "call_record_id", nullable = false)
    private CallRecord callRecord;

    @Enumerated(EnumType.STRING)
    @Column(name = "component", nullable = false, length = 32)
    private ComponentType component;

    @Enumerated(EnumType.STRING)
    @Column(name = "failure_category", nullable = false, length = 32)
    private FailureCategory failureCategory;

    @Enumerated(EnumType.STRING)
    @Column(name = "severity", nullable = false, length = 16)
    private Severity severity;

    @Column(name = "error_description", nullable = false, length = 500)
    private String errorDescription;

    @Column(name = "automated_detection", nullable = false)
    private boolean automatedDetection = true;

    @Column(name = "detection_timestamp", nullable = false)
    private LocalDateTime detectionTimestamp;

    @Enumerated(EnumType.STRING)
    @Column(name = "investigation_status", nullable = false, length = 32)
    private RcaStatus investigationStatus = RcaStatus.OPEN;

    public FailureRecord() {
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

    public CallRecord getCallRecord() {
        return callRecord;
    }

    public void setCallRecord(CallRecord callRecord) {
        this.callRecord = callRecord;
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
}
