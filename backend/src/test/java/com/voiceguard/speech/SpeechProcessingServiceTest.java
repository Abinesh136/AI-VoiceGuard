package com.voiceguard.speech;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.voiceguard.config.VoiceGuardProperties;

class SpeechProcessingServiceTest {

    private SpeechProcessingService speechProcessingService;

    @BeforeEach
    void setUp() {
        speechProcessingService = new SpeechProcessingService(new VoiceGuardProperties());
    }

    @Test
    @DisplayName("Should compute exact Levenshtein Word Error Rate (WER)")
    void shouldComputeWordErrorRate() {
        assertThat(speechProcessingService.computeWordErrorRate(
                "I want to cancel my flight",
                "I want to cancel my flight")).isCloseTo(0.0, within(0.0001));

        // 1 substitution out of 6 words = 0.1667
        assertThat(speechProcessingService.computeWordErrorRate(
                "I want to cancel my flight",
                "I want to book my flight")).isCloseTo(1.0 / 6.0, within(0.001));

        // 1 substitution (refund->renew) + 3 deletions (my, cancelled, annual) = 4 edits / 6 words = 0.6667
        assertThat(speechProcessingService.computeWordErrorRate(
                "Please refund my cancelled annual subscription",
                "Please renew subscription")).isCloseTo(4.0 / 6.0, within(0.001));
    }

    @Test
    @DisplayName("Should detect critical intent flip and degraded acoustic telemetry")
    void shouldDetectIntentFlipAndAcousticNoise() {
        SpeechAnalysisResult result = speechProcessingService.analyzeUtterance(
                "I want to book my flight.",
                "I want to cancel my flight.",
                0.42,
                6.8,
                2500);

        assertThat(result.getExpectedIntent()).isEqualTo("CANCEL_FLIGHT");
        assertThat(result.getDetectedIntent()).isEqualTo("BOOK_FLIGHT");
        assertThat(result.isIntentFlipDetected()).isTrue();
        assertThat(result.getNoiseLevel()).isEqualTo("HIGH_NOISE");
        assertThat(result.getQualityStatus()).isEqualTo("DEGRADED");
        assertThat(result.getDiagnosticSummary()).contains("Critical intent flip");
    }

    @Test
    @DisplayName("Should classify clean speech utterance as HEALTHY and generate contextual reply")
    void shouldAnalyzeHealthySpeech() {
        SpeechAnalysisResult result = speechProcessingService.analyzeUtterance(
                "What is my account balance for this month?",
                "What is my account balance for this month?",
                0.95,
                24.0,
                2800);

        assertThat(result.getWordErrorRate()).isEqualTo(0.0);
        assertThat(result.getDetectedIntent()).isEqualTo("BILLING_INQUIRY");
        assertThat(result.isIntentFlipDetected()).isFalse();
        assertThat(result.getNoiseLevel()).isEqualTo("CLEAR");
        assertThat(result.getQualityStatus()).isEqualTo("HEALTHY");

        String reply = speechProcessingService.generateAgentReply(
                "AGENT-BILLING-03", result.getDetectedIntent(), result.getAsrTranscript());
        assertThat(reply).containsIgnoringCase("balance");
    }
}
