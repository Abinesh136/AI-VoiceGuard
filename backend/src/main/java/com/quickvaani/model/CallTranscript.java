package com.quickvaani.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "call_transcripts")
public class CallTranscript {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "call_session_id", nullable = false)
    private Long callSessionId;

    @Column(name = "speaker_role", nullable = false, length = 24)
    private String speakerRole; // CUSTOMER, PARTNER, AI_AGENT, SUPERVISOR

    @Column(name = "speaker_name", length = 120)
    private String speakerName;

    @Column(name = "detected_language", nullable = false, length = 16)
    private String detectedLanguage;

    @Column(name = "original_text", nullable = false, columnDefinition = "TEXT")
    private String originalText;

    @Column(name = "target_language", nullable = false, length = 16)
    private String targetLanguage;

    @Column(name = "translated_text", nullable = false, columnDefinition = "TEXT")
    private String translatedText;

    @Column(name = "english_gloss", columnDefinition = "TEXT")
    private String englishGloss;

    @Column(name = "sentiment_score")
    private Double sentimentScore = 0.0;

    @Column(name = "trigger_tags", length = 255)
    private String triggerTags;

    @Column(name = "created_at")
    private LocalDateTime createdAt = LocalDateTime.now();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getCallSessionId() { return callSessionId; }
    public void setCallSessionId(Long callSessionId) { this.callSessionId = callSessionId; }
    public String getSpeakerRole() { return speakerRole; }
    public void setSpeakerRole(String speakerRole) { this.speakerRole = speakerRole; }
    public String getSpeakerName() { return speakerName; }
    public void setSpeakerName(String speakerName) { this.speakerName = speakerName; }
    public String getDetectedLanguage() { return detectedLanguage; }
    public void setDetectedLanguage(String detectedLanguage) { this.detectedLanguage = detectedLanguage; }
    public String getOriginalText() { return originalText; }
    public void setOriginalText(String originalText) { this.originalText = originalText; }
    public String getTargetLanguage() { return targetLanguage; }
    public void setTargetLanguage(String targetLanguage) { this.targetLanguage = targetLanguage; }
    public String getTranslatedText() { return translatedText; }
    public void setTranslatedText(String translatedText) { this.translatedText = translatedText; }
    public String getEnglishGloss() { return englishGloss; }
    public void setEnglishGloss(String englishGloss) { this.englishGloss = englishGloss; }
    public Double getSentimentScore() { return sentimentScore; }
    public void setSentimentScore(Double sentimentScore) { this.sentimentScore = sentimentScore; }
    public String getTriggerTags() { return triggerTags; }
    public void setTriggerTags(String triggerTags) { this.triggerTags = triggerTags; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
