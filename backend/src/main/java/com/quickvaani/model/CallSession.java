package com.quickvaani.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "call_sessions")
public class CallSession {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "session_code", nullable = false, unique = true, length = 40)
    private String sessionCode;

    @Column(name = "order_id", nullable = false)
    private Long orderId;

    @Column(name = "customer_id", nullable = false)
    private Long customerId;

    @Column(name = "partner_id", nullable = false)
    private Long partnerId;

    @Column(name = "customer_language", nullable = false, length = 16)
    private String customerLanguage;

    @Column(name = "partner_language", nullable = false, length = 16)
    private String partnerLanguage;

    @Column(name = "auto_detect_enabled", nullable = false)
    private Boolean autoDetectEnabled = true;

    @Column(nullable = false, length = 24)
    private String status = "ACTIVE"; // RINGING, ACTIVE, ENDED, ESCALATED

    @Column(name = "avg_sentiment")
    private Double avgSentiment = 0.25;

    @Column(name = "risk_level", length = 16)
    private String riskLevel = "LOW"; // LOW, MEDIUM, HIGH

    @Column(name = "ai_summary", columnDefinition = "TEXT")
    private String aiSummary;

    @Column(name = "outcome_tag", length = 40)
    private String outcomeTag = "IN_PROGRESS";

    @Column(name = "duration_seconds")
    private Integer durationSeconds = 0;

    @Column(name = "started_at")
    private LocalDateTime startedAt = LocalDateTime.now();

    @Column(name = "ended_at")
    private LocalDateTime endedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getSessionCode() { return sessionCode; }
    public void setSessionCode(String sessionCode) { this.sessionCode = sessionCode; }
    public Long getOrderId() { return orderId; }
    public void setOrderId(Long orderId) { this.orderId = orderId; }
    public Long getCustomerId() { return customerId; }
    public void setCustomerId(Long customerId) { this.customerId = customerId; }
    public Long getPartnerId() { return partnerId; }
    public void setPartnerId(Long partnerId) { this.partnerId = partnerId; }
    public String getCustomerLanguage() { return customerLanguage; }
    public void setCustomerLanguage(String customerLanguage) { this.customerLanguage = customerLanguage; }
    public String getPartnerLanguage() { return partnerLanguage; }
    public void setPartnerLanguage(String partnerLanguage) { this.partnerLanguage = partnerLanguage; }
    public Boolean getAutoDetectEnabled() { return autoDetectEnabled; }
    public void setAutoDetectEnabled(Boolean autoDetectEnabled) { this.autoDetectEnabled = autoDetectEnabled; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Double getAvgSentiment() { return avgSentiment; }
    public void setAvgSentiment(Double avgSentiment) { this.avgSentiment = avgSentiment; }
    public String getRiskLevel() { return riskLevel; }
    public void setRiskLevel(String riskLevel) { this.riskLevel = riskLevel; }
    public String getAiSummary() { return aiSummary; }
    public void setAiSummary(String aiSummary) { this.aiSummary = aiSummary; }
    public String getOutcomeTag() { return outcomeTag; }
    public void setOutcomeTag(String outcomeTag) { this.outcomeTag = outcomeTag; }
    public Integer getDurationSeconds() { return durationSeconds; }
    public void setDurationSeconds(Integer durationSeconds) { this.durationSeconds = durationSeconds; }
    public LocalDateTime getStartedAt() { return startedAt; }
    public void setStartedAt(LocalDateTime startedAt) { this.startedAt = startedAt; }
    public LocalDateTime getEndedAt() { return endedAt; }
    public void setEndedAt(LocalDateTime endedAt) { this.endedAt = endedAt; }
}
