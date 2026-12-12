package com.voiceguard.speech;

/**
 * Structured telemetry output produced by the VoiceGuard Speech Processing Engine
 * for an utterance turn during a live or simulated call.
 */
public class SpeechAnalysisResult {

    private String referenceTranscript;
    private String asrTranscript;
    private double wordErrorRate;
    private double asrConfidence;
    private double audioSnrDb;
    private String noiseLevel;
    private String expectedIntent;
    private String detectedIntent;
    private boolean intentFlipDetected;
    private String qualityStatus;
    private String diagnosticSummary;
    private int wordCount;
    private double speakingRateWpm;

    public SpeechAnalysisResult() {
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

    public double getWordErrorRate() {
        return wordErrorRate;
    }

    public void setWordErrorRate(double wordErrorRate) {
        this.wordErrorRate = wordErrorRate;
    }

    public double getAsrConfidence() {
        return asrConfidence;
    }

    public void setAsrConfidence(double asrConfidence) {
        this.asrConfidence = asrConfidence;
    }

    public double getAudioSnrDb() {
        return audioSnrDb;
    }

    public void setAudioSnrDb(double audioSnrDb) {
        this.audioSnrDb = audioSnrDb;
    }

    public String getNoiseLevel() {
        return noiseLevel;
    }

    public void setNoiseLevel(String noiseLevel) {
        this.noiseLevel = noiseLevel;
    }

    public String getExpectedIntent() {
        return expectedIntent;
    }

    public void setExpectedIntent(String expectedIntent) {
        this.expectedIntent = expectedIntent;
    }

    public String getDetectedIntent() {
        return detectedIntent;
    }

    public void setDetectedIntent(String detectedIntent) {
        this.detectedIntent = detectedIntent;
    }

    public boolean isIntentFlipDetected() {
        return intentFlipDetected;
    }

    public void setIntentFlipDetected(boolean intentFlipDetected) {
        this.intentFlipDetected = intentFlipDetected;
    }

    public String getQualityStatus() {
        return qualityStatus;
    }

    public void setQualityStatus(String qualityStatus) {
        this.qualityStatus = qualityStatus;
    }

    public String getDiagnosticSummary() {
        return diagnosticSummary;
    }

    public void setDiagnosticSummary(String diagnosticSummary) {
        this.diagnosticSummary = diagnosticSummary;
    }

    public int getWordCount() {
        return wordCount;
    }

    public void setWordCount(int wordCount) {
        this.wordCount = wordCount;
    }

    public double getSpeakingRateWpm() {
        return speakingRateWpm;
    }

    public void setSpeakingRateWpm(double speakingRateWpm) {
        this.speakingRateWpm = speakingRateWpm;
    }
}
