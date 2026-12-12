package com.voiceguard.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import com.voiceguard.enums.ComponentType;
import com.voiceguard.enums.FailureCategory;
import com.voiceguard.enums.RcaStatus;
import com.voiceguard.enums.Severity;

/**
 * Response DTO representing an evidence-based RCA investigation report.
 */
public class RcaReportResponse {

    private Long id;
    private String reportId;
    private String callId;
    private String problemDescription;
    private ComponentType affectedComponent;
    private FailureCategory failureCategory;
    private String suspectedRootCause;
    private String verifiedRootCause;
    private String supportingEvidence;
    private BigDecimal confidenceScore;
    private Severity severity;
    private String customerImpact;
    private String recommendedAction;
    private String verificationResults;
    private RcaStatus resolutionStatus;
    private boolean humanVerified;
    private LocalDateTime investigationTimestamp;
    private List<InvestigationNoteResponse> notes;

    public RcaReportResponse() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getReportId() {
        return reportId;
    }

    public void setReportId(String reportId) {
        this.reportId = reportId;
    }

    public String getCallId() {
        return callId;
    }

    public void setCallId(String callId) {
        this.callId = callId;
    }

    public String getProblemDescription() {
        return problemDescription;
    }

    public void setProblemDescription(String problemDescription) {
        this.problemDescription = problemDescription;
    }

    public ComponentType getAffectedComponent() {
        return affectedComponent;
    }

    public void setAffectedComponent(ComponentType affectedComponent) {
        this.affectedComponent = affectedComponent;
    }

    public FailureCategory getFailureCategory() {
        return failureCategory;
    }

    public void setFailureCategory(FailureCategory failureCategory) {
        this.failureCategory = failureCategory;
    }

    public String getSuspectedRootCause() {
        return suspectedRootCause;
    }

    public void setSuspectedRootCause(String suspectedRootCause) {
        this.suspectedRootCause = suspectedRootCause;
    }

    public String getVerifiedRootCause() {
        return verifiedRootCause;
    }

    public void setVerifiedRootCause(String verifiedRootCause) {
        this.verifiedRootCause = verifiedRootCause;
    }

    public String getSupportingEvidence() {
        return supportingEvidence;
    }

    public void setSupportingEvidence(String supportingEvidence) {
        this.supportingEvidence = supportingEvidence;
    }

    public BigDecimal getConfidenceScore() {
        return confidenceScore;
    }

    public void setConfidenceScore(BigDecimal confidenceScore) {
        this.confidenceScore = confidenceScore;
    }

    public Severity getSeverity() {
        return severity;
    }

    public void setSeverity(Severity severity) {
        this.severity = severity;
    }

    public String getCustomerImpact() {
        return customerImpact;
    }

    public void setCustomerImpact(String customerImpact) {
        this.customerImpact = customerImpact;
    }

    public String getRecommendedAction() {
        return recommendedAction;
    }

    public void setRecommendedAction(String recommendedAction) {
        this.recommendedAction = recommendedAction;
    }

    public String getVerificationResults() {
        return verificationResults;
    }

    public void setVerificationResults(String verificationResults) {
        this.verificationResults = verificationResults;
    }

    public RcaStatus getResolutionStatus() {
        return resolutionStatus;
    }

    public void setResolutionStatus(RcaStatus resolutionStatus) {
        this.resolutionStatus = resolutionStatus;
    }

    public boolean isHumanVerified() {
        return humanVerified;
    }

    public void setHumanVerified(boolean humanVerified) {
        this.humanVerified = humanVerified;
    }

    public LocalDateTime getInvestigationTimestamp() {
        return investigationTimestamp;
    }

    public void setInvestigationTimestamp(LocalDateTime investigationTimestamp) {
        this.investigationTimestamp = investigationTimestamp;
    }

    public List<InvestigationNoteResponse> getNotes() {
        return notes;
    }

    public void setNotes(List<InvestigationNoteResponse> notes) {
        this.notes = notes;
    }
}
