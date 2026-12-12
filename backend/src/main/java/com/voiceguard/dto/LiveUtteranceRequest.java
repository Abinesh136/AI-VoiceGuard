package com.voiceguard.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Request payload representing a live caller speech turn captured via browser
 * Web Speech API / microphone or interactive text input.
 */
public class LiveUtteranceRequest {

    @NotBlank(message = "spokenText is required")
    @Size(max = 2000)
    private String spokenText;

    @Size(max = 2000)
    private String referenceTranscript;

    @DecimalMin("0.0")
    @DecimalMax("1.0")
    private Double asrConfidence;

    private Double audioSnrDb;

    private Integer audioDurationMs;

    /**
     * Optional real-time fault injection profile for testing live observability:
     * NONE, NOISY_ASR, LLM_TIMEOUT, TTS_ERROR, HIGH_LATENCY, TELEPHONY_DROP.
     */
    private String faultProfile = "NONE";

    private boolean autoRunRca = true;

    public LiveUtteranceRequest() {
    }

    public String getSpokenText() {
        return spokenText;
    }

    public void setSpokenText(String spokenText) {
        this.spokenText = spokenText;
    }

    public String getReferenceTranscript() {
        return referenceTranscript;
    }

    public void setReferenceTranscript(String referenceTranscript) {
        this.referenceTranscript = referenceTranscript;
    }

    public Double getAsrConfidence() {
        return asrConfidence;
    }

    public void setAsrConfidence(Double asrConfidence) {
        this.asrConfidence = asrConfidence;
    }

    public Double getAudioSnrDb() {
        return audioSnrDb;
    }

    public void setAudioSnrDb(Double audioSnrDb) {
        this.audioSnrDb = audioSnrDb;
    }

    public Integer getAudioDurationMs() {
        return audioDurationMs;
    }

    public void setAudioDurationMs(Integer audioDurationMs) {
        this.audioDurationMs = audioDurationMs;
    }

    public String getFaultProfile() {
        return faultProfile;
    }

    public void setFaultProfile(String faultProfile) {
        this.faultProfile = faultProfile;
    }

    public boolean isAutoRunRca() {
        return autoRunRca;
    }

    public void setAutoRunRca(boolean autoRunRca) {
        this.autoRunRca = autoRunRca;
    }
}
