package com.quickvaani.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "escalation_alerts")
public class EscalationAlert {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "order_id", nullable = false)
    private Long orderId;

    @Column(name = "call_session_id")
    private Long callSessionId;

    @Column(name = "order_code", length = 32)
    private String orderCode;

    @Column(name = "customer_name", length = 120)
    private String customerName;

    @Column(name = "detected_language", length = 16)
    private String detectedLanguage;

    @Column(name = "trigger_type", nullable = false, length = 120)
    private String triggerType;

    @Column(nullable = false, length = 16)
    private String severity; // MEDIUM, HIGH, CRITICAL

    @Column(name = "sentiment_score", nullable = false)
    private Double sentimentScore;

    @Column(name = "utterance_excerpt", columnDefinition = "TEXT")
    private String utteranceExcerpt;

    @Column(name = "english_excerpt", columnDefinition = "TEXT")
    private String englishExcerpt;

    @Column(name = "context_summary", columnDefinition = "TEXT")
    private String contextSummary;

    @Column(name = "next_best_action", columnDefinition = "TEXT")
    private String nextBestAction;

    @Column(name = "handoff_status", nullable = false, length = 24)
    private String handoffStatus = "OPEN"; // OPEN, HANDED_OFF, RESOLVED

    @Column(name = "assigned_supervisor", length = 120)
    private String assignedSupervisor;

    @Column(name = "created_at")
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "resolved_at")
    private LocalDateTime resolvedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getOrderId() { return orderId; }
    public void setOrderId(Long orderId) { this.orderId = orderId; }
    public Long getCallSessionId() { return callSessionId; }
    public void setCallSessionId(Long callSessionId) { this.callSessionId = callSessionId; }
    public String getOrderCode() { return orderCode; }
    public void setOrderCode(String orderCode) { this.orderCode = orderCode; }
    public String getCustomerName() { return customerName; }
    public void setCustomerName(String customerName) { this.customerName = customerName; }
    public String getDetectedLanguage() { return detectedLanguage; }
    public void setDetectedLanguage(String detectedLanguage) { this.detectedLanguage = detectedLanguage; }
    public String getTriggerType() { return triggerType; }
    public void setTriggerType(String triggerType) { this.triggerType = triggerType; }
    public String getSeverity() { return severity; }
    public void setSeverity(String severity) { this.severity = severity; }
    public Double getSentimentScore() { return sentimentScore; }
    public void setSentimentScore(Double sentimentScore) { this.sentimentScore = sentimentScore; }
    public String getUtteranceExcerpt() { return utteranceExcerpt; }
    public void setUtteranceExcerpt(String utteranceExcerpt) { this.utteranceExcerpt = utteranceExcerpt; }
    public String getEnglishExcerpt() { return englishExcerpt; }
    public void setEnglishExcerpt(String englishExcerpt) { this.englishExcerpt = englishExcerpt; }
    public String getContextSummary() { return contextSummary; }
    public void setContextSummary(String contextSummary) { this.contextSummary = contextSummary; }
    public String getNextBestAction() { return nextBestAction; }
    public void setNextBestAction(String nextBestAction) { this.nextBestAction = nextBestAction; }
    public String getHandoffStatus() { return handoffStatus; }
    public void setHandoffStatus(String handoffStatus) { this.handoffStatus = handoffStatus; }
    public String getAssignedSupervisor() { return assignedSupervisor; }
    public void setAssignedSupervisor(String assignedSupervisor) { this.assignedSupervisor = assignedSupervisor; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getResolvedAt() { return resolvedAt; }
    public void setResolvedAt(LocalDateTime resolvedAt) { this.resolvedAt = resolvedAt; }
}
