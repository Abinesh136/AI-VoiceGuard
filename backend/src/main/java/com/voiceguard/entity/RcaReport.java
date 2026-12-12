package com.voiceguard.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.voiceguard.enums.ComponentType;
import com.voiceguard.enums.FailureCategory;
import com.voiceguard.enums.RcaStatus;
import com.voiceguard.enums.Severity;

import jakarta.persistence.CascadeType;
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
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

/**
 * JPA entity representing an evidence-based Root Cause Analysis (RCA) report.
 */
@Entity
@Table(
    name = "rca_reports",
    indexes = {
        @Index(name = "idx_rca_call_record_id", columnList = "call_record_id"),
        @Index(name = "idx_rca_status", columnList = "resolution_status"),
        @Index(name = "idx_rca_severity", columnList = "severity"),
        @Index(name = "idx_rca_category", columnList = "failure_category")
    }
)
public class RcaReport extends BaseAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "report_id", nullable = false, unique = true, length = 64)
    private String reportId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "call_record_id", nullable = false)
    private CallRecord callRecord;

    @Column(name = "problem_description", nullable = false, columnDefinition = "TEXT")
    private String problemDescription;

    @Enumerated(EnumType.STRING)
    @Column(name = "affected_component", nullable = false, length = 32)
    private ComponentType affectedComponent;

    @Enumerated(EnumType.STRING)
    @Column(name = "failure_category", nullable = false, length = 32)
    private FailureCategory failureCategory;

    @Column(name = "suspected_root_cause", nullable = false, columnDefinition = "TEXT")
    private String suspectedRootCause;

    @Column(name = "verified_root_cause", columnDefinition = "TEXT")
    private String verifiedRootCause;

    @Column(name = "supporting_evidence", nullable = false, columnDefinition = "TEXT")
    private String supportingEvidence;

    @Column(name = "confidence_score", nullable = false, precision = 5, scale = 2)
    private BigDecimal confidenceScore;

    @Enumerated(EnumType.STRING)
    @Column(name = "severity", nullable = false, length = 16)
    private Severity severity;

    @Column(name = "customer_impact", nullable = false, length = 500)
    private String customerImpact;

    @Column(name = "recommended_action", nullable = false, columnDefinition = "TEXT")
    private String recommendedAction;

    @Column(name = "verification_results", columnDefinition = "TEXT")
    private String verificationResults;

    @Enumerated(EnumType.STRING)
    @Column(name = "resolution_status", nullable = false, length = 32)
    private RcaStatus resolutionStatus = RcaStatus.OPEN;

    @Column(name = "human_verified", nullable = false)
    private boolean humanVerified = false;

    @Column(name = "investigation_timestamp", nullable = false)
    private LocalDateTime investigationTimestamp;

    @OneToMany(mappedBy = "rcaReport", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<InvestigationNote> notes = new ArrayList<>();

    public RcaReport() {
    }

    public void addNote(InvestigationNote note) {
        notes.add(note);
        note.setRcaReport(this);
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

    public CallRecord getCallRecord() {
        return callRecord;
    }

    public void setCallRecord(CallRecord callRecord) {
        this.callRecord = callRecord;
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

    public List<InvestigationNote> getNotes() {
        return notes;
    }

    public void setNotes(List<InvestigationNote> notes) {
        this.notes = notes;
    }
}
