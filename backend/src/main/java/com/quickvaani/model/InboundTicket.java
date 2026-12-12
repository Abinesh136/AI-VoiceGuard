package com.quickvaani.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "inbound_tickets")
public class InboundTicket {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "ticket_code", nullable = false, unique = true, length = 32)
    private String ticketCode;

    @Column(name = "order_code", length = 32)
    private String orderCode;

    @Column(name = "customer_name", nullable = false, length = 120)
    private String customerName;

    @Column(name = "detected_language", nullable = false, length = 16)
    private String detectedLanguage;

    @Column(name = "original_query", nullable = false, columnDefinition = "TEXT")
    private String originalQuery;

    @Column(name = "english_translation", columnDefinition = "TEXT")
    private String englishTranslation;

    @Column(name = "detected_intent", nullable = false, length = 64)
    private String detectedIntent;

    @Column(name = "ai_response_english", columnDefinition = "TEXT")
    private String aiResponseEnglish;

    @Column(name = "ai_response_localized", columnDefinition = "TEXT")
    private String aiResponseLocalized;

    @Column(name = "confidence_score")
    private Double confidenceScore = 0.93;

    @Column(name = "resolution_status", nullable = false, length = 24)
    private String resolutionStatus; // AI_RESOLVED, SMART_ROUTED, ESCALATED

    @Column(name = "routed_team", length = 64)
    private String routedTeam;

    @Column(name = "created_at")
    private LocalDateTime createdAt = LocalDateTime.now();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getTicketCode() { return ticketCode; }
    public void setTicketCode(String ticketCode) { this.ticketCode = ticketCode; }
    public String getOrderCode() { return orderCode; }
    public void setOrderCode(String orderCode) { this.orderCode = orderCode; }
    public String getCustomerName() { return customerName; }
    public void setCustomerName(String customerName) { this.customerName = customerName; }
    public String getDetectedLanguage() { return detectedLanguage; }
    public void setDetectedLanguage(String detectedLanguage) { this.detectedLanguage = detectedLanguage; }
    public String getOriginalQuery() { return originalQuery; }
    public void setOriginalQuery(String originalQuery) { this.originalQuery = originalQuery; }
    public String getEnglishTranslation() { return englishTranslation; }
    public void setEnglishTranslation(String englishTranslation) { this.englishTranslation = englishTranslation; }
    public String getDetectedIntent() { return detectedIntent; }
    public void setDetectedIntent(String detectedIntent) { this.detectedIntent = detectedIntent; }
    public String getAiResponseEnglish() { return aiResponseEnglish; }
    public void setAiResponseEnglish(String aiResponseEnglish) { this.aiResponseEnglish = aiResponseEnglish; }
    public String getAiResponseLocalized() { return aiResponseLocalized; }
    public void setAiResponseLocalized(String aiResponseLocalized) { this.aiResponseLocalized = aiResponseLocalized; }
    public Double getConfidenceScore() { return confidenceScore; }
    public void setConfidenceScore(Double confidenceScore) { this.confidenceScore = confidenceScore; }
    public String getResolutionStatus() { return resolutionStatus; }
    public void setResolutionStatus(String resolutionStatus) { this.resolutionStatus = resolutionStatus; }
    public String getRoutedTeam() { return routedTeam; }
    public void setRoutedTeam(String routedTeam) { this.routedTeam = routedTeam; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
