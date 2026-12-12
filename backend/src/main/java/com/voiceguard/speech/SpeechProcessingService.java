package com.voiceguard.speech;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import org.springframework.stereotype.Service;

import com.voiceguard.config.VoiceGuardProperties;

/**
 * Speech Processing Engine providing quantitative ASR & acoustic quality telemetry:
 * - Levenshtein word-level Word Error Rate (WER)
 * - Acoustic Signal-to-Noise Ratio (SNR dB) classification
 * - Intent classification and critical intent-flip detection
 * - Context-aware conversational response synthesis for live Voice AI sessions
 */
@Service
public class SpeechProcessingService {

    private static final Map<String, Set<String>> CONFLICTING_INTENTS = Map.of(
            "CANCEL_FLIGHT", Set.of("BOOK_FLIGHT"),
            "BOOK_FLIGHT", Set.of("CANCEL_FLIGHT"),
            "REFUND_REQUEST", Set.of("RENEW_SUBSCRIPTION"),
            "RENEW_SUBSCRIPTION", Set.of("REFUND_REQUEST"),
            "STOP_SERVICE", Set.of("START_SERVICE"),
            "START_SERVICE", Set.of("STOP_SERVICE")
    );

    private final VoiceGuardProperties properties;

    public SpeechProcessingService(VoiceGuardProperties properties) {
        this.properties = properties;
    }

    /**
     * Analyzes a live or simulated utterance across transcript accuracy (WER),
     * acoustic quality (SNR dB), ASR confidence, and caller intent integrity.
     */
    public SpeechAnalysisResult analyzeUtterance(
            String asrTranscript,
            String referenceTranscript,
            Double rawConfidence,
            Double rawSnrDb,
            Integer audioDurationMs) {

        String cleanAsr = asrTranscript == null ? "" : asrTranscript.trim();
        String cleanRef = (referenceTranscript == null || referenceTranscript.isBlank())
                ? cleanAsr
                : referenceTranscript.trim();

        double wer = computeWordErrorRate(cleanRef, cleanAsr);
        double snrDb = rawSnrDb != null ? round(rawSnrDb, 1) : 22.5;
        double confidence = rawConfidence != null
                ? clamp(round(rawConfidence, 3), 0.0, 1.0)
                : estimateConfidenceFromTelemetry(wer, snrDb);

        String noiseLevel = classifyNoiseLevel(snrDb);
        String expectedIntent = classifyIntent(cleanRef);
        String detectedIntent = classifyIntent(cleanAsr);
        boolean intentFlip = isCriticalIntentFlip(expectedIntent, detectedIntent);

        List<String> tokens = tokenize(cleanAsr);
        int wordCount = tokens.size();
        double durationSec = (audioDurationMs != null && audioDurationMs > 0)
                ? audioDurationMs / 1000.0
                : Math.max(1.5, wordCount / 2.4);
        double wpm = round((wordCount / durationSec) * 60.0, 1);

        VoiceGuardProperties.Thresholds t = properties.getThresholds();
        List<String> warnings = new ArrayList<>();
        if (intentFlip) {
            warnings.add("Critical intent flip (" + expectedIntent + " -> " + detectedIntent + ")");
        }
        if (wer > t.getWordErrorRateMax()) {
            warnings.add(String.format(Locale.ROOT, "WER %.1f%% exceeded %.1f%% threshold",
                    wer * 100.0, t.getWordErrorRateMax() * 100.0));
        }
        if (confidence < t.getAsrConfidenceMin()) {
            warnings.add(String.format(Locale.ROOT, "ASR confidence %.0f%% below %.0f%% minimum",
                    confidence * 100.0, t.getAsrConfidenceMin() * 100.0));
        }
        if (snrDb < t.getMinSnrDb()) {
            warnings.add(String.format(Locale.ROOT, "High acoustic noise (SNR %.1f dB < %.1f dB)",
                    snrDb, t.getMinSnrDb()));
        }

        String qualityStatus;
        if (intentFlip || wer > Math.max(0.40, t.getWordErrorRateMax()) || confidence < 0.50) {
            qualityStatus = "DEGRADED";
        } else if (!warnings.isEmpty()) {
            qualityStatus = "WARNING";
        } else {
            qualityStatus = "HEALTHY";
        }

        String summary = warnings.isEmpty()
                ? String.format(Locale.ROOT, "Clear speech recognition (WER %.1f%%, confidence %.0f%%, SNR %.1f dB)",
                        wer * 100.0, confidence * 100.0, snrDb)
                : String.join("; ", warnings);

        SpeechAnalysisResult result = new SpeechAnalysisResult();
        result.setReferenceTranscript(cleanRef);
        result.setAsrTranscript(cleanAsr);
        result.setWordErrorRate(round(wer, 4));
        result.setAsrConfidence(confidence);
        result.setAudioSnrDb(snrDb);
        result.setNoiseLevel(noiseLevel);
        result.setExpectedIntent(expectedIntent);
        result.setDetectedIntent(detectedIntent);
        result.setIntentFlipDetected(intentFlip);
        result.setQualityStatus(qualityStatus);
        result.setDiagnosticSummary(summary);
        result.setWordCount(wordCount);
        result.setSpeakingRateWpm(wpm);
        return result;
    }

    /**
     * Computes standard Word Error Rate (WER) via word-level Levenshtein distance:
     * WER = (Substitutions + Deletions + Insertions) / Reference Word Count.
     */
    public double computeWordErrorRate(String reference, String hypothesis) {
        List<String> refWords = tokenize(reference);
        List<String> hypWords = tokenize(hypothesis);

        if (refWords.isEmpty()) {
            return hypWords.isEmpty() ? 0.0 : 1.0;
        }

        int n = refWords.size();
        int m = hypWords.size();
        int[][] dp = new int[n + 1][m + 1];

        for (int i = 0; i <= n; i++) {
            dp[i][0] = i;
        }
        for (int j = 0; j <= m; j++) {
            dp[0][j] = j;
        }

        for (int i = 1; i <= n; i++) {
            for (int j = 1; j <= m; j++) {
                int cost = refWords.get(i - 1).equals(hypWords.get(j - 1)) ? 0 : 1;
                dp[i][j] = Math.min(
                        Math.min(dp[i - 1][j] + 1, dp[i][j - 1] + 1),
                        dp[i - 1][j - 1] + cost
                );
            }
        }

        return Math.min(1.0, (double) dp[n][m] / n);
    }

    /**
     * Classifies caller intent from normalized transcript text.
     */
    public String classifyIntent(String transcript) {
        if (transcript == null || transcript.isBlank()) {
            return "EMPTY_UTTERANCE";
        }
        String text = transcript.toLowerCase(Locale.ROOT);
        if (text.contains("cancel") && (text.contains("flight") || text.contains("ticket") || text.contains("booking"))) {
            return "CANCEL_FLIGHT";
        }
        if ((text.contains("book") || text.contains("reserve")) && (text.contains("flight") || text.contains("ticket"))) {
            return "BOOK_FLIGHT";
        }
        if (text.contains("refund")) {
            return "REFUND_REQUEST";
        }
        if (text.contains("renew") && text.contains("subscription")) {
            return "RENEW_SUBSCRIPTION";
        }
        if (text.contains("cancel") && text.contains("subscription")) {
            return "REFUND_REQUEST";
        }
        if (text.contains("stop") || text.contains("deactivate") || text.contains("pause")) {
            return "STOP_SERVICE";
        }
        if (text.contains("start") || text.contains("activate") || text.contains("enable")) {
            return "START_SERVICE";
        }
        if (text.contains("balance") || text.contains("invoice") || text.contains("bill") || text.contains("payment")) {
            return "BILLING_INQUIRY";
        }
        if (text.contains("reschedule") || text.contains("appointment")) {
            return "RESCHEDULE_APPOINTMENT";
        }
        if (text.contains("delivery") || text.contains("order") || text.contains("package") || text.contains("eta")) {
            return "DELIVERY_STATUS";
        }
        if (text.contains("status") || text.contains("reservation")) {
            return "RESERVATION_STATUS";
        }
        return "GENERAL_INQUIRY";
    }

    public boolean isCriticalIntentFlip(String expectedIntent, String detectedIntent) {
        if (expectedIntent == null || detectedIntent == null || expectedIntent.equals(detectedIntent)) {
            return false;
        }
        Set<String> conflicts = CONFLICTING_INTENTS.get(expectedIntent);
        return conflicts != null && conflicts.contains(detectedIntent);
    }

    public String classifyNoiseLevel(double snrDb) {
        if (snrDb < 10.0) {
            return "HIGH_NOISE";
        }
        if (snrDb < 16.0) {
            return "MODERATE_NOISE";
        }
        return "CLEAR";
    }

    /**
     * Simulates noisy ASR corruption when a user tests the NOISY_ASR live fault profile.
     */
    public String simulateNoisyAsrCorruption(String spokenText) {
        if (spokenText == null || spokenText.isBlank()) {
            return "";
        }
        String lower = spokenText.toLowerCase(Locale.ROOT);
        if (lower.contains("cancel")) {
            return spokenText.replaceAll("(?i)\\bcancel\\b", "book");
        }
        if (lower.contains("refund")) {
            return spokenText.replaceAll("(?i)\\brefund\\b", "renew");
        }
        if (lower.contains("stop")) {
            return spokenText.replaceAll("(?i)\\bstop\\b", "start");
        }
        List<String> words = new ArrayList<>(List.of(spokenText.trim().split("\\s+")));
        if (words.size() >= 3) {
            words.set(words.size() / 2, "uh");
            words.set(words.size() - 1, "mumbled");
            return String.join(" ", words);
        }
        return spokenText + " static";
    }

    /**
     * Synthesizes a contextual Voice AI agent reply based on the ASR-detected intent.
     */
    public String generateAgentReply(String agentId, String detectedIntent, String asrTranscript) {
        return switch (detectedIntent) {
            case "CANCEL_FLIGHT" -> "I have located your itinerary and initiated the flight cancellation request.";
            case "BOOK_FLIGHT" -> "Your new flight booking has been confirmed and the itinerary is sent.";
            case "REFUND_REQUEST" -> "I have submitted your refund request; you will receive confirmation within 24 hours.";
            case "RENEW_SUBSCRIPTION" -> "Your annual subscription renewal has been processed automatically.";
            case "STOP_SERVICE" -> "Your service has been paused immediately as requested.";
            case "START_SERVICE" -> "Your service is now activated and ready to use.";
            case "BILLING_INQUIRY" -> "Your current account balance is verified and no overdue charges were found.";
            case "RESCHEDULE_APPOINTMENT" -> "Your appointment has been rescheduled to the next available morning slot.";
            case "DELIVERY_STATUS" -> "Your package is out for delivery and scheduled to arrive today.";
            case "RESERVATION_STATUS" -> "Your reservation is confirmed and currently on schedule.";
            case "EMPTY_UTTERANCE" -> "I did not catch that clearly. Could you please repeat your request?";
            default -> "Understood. " + (agentId != null ? agentId : "VoiceGuard Agent")
                    + " received your request regarding \"" + truncate(asrTranscript, 80) + "\" and logged it for follow-up.";
        };
    }

    private double estimateConfidenceFromTelemetry(double wer, double snrDb) {
        double base = 0.96 - (wer * 0.65);
        if (snrDb < 10.0) {
            base -= 0.22;
        } else if (snrDb < 16.0) {
            base -= 0.08;
        }
        return clamp(round(base, 3), 0.25, 0.99);
    }

    private List<String> tokenize(String text) {
        if (text == null || text.isBlank()) {
            return List.of();
        }
        String normalized = text.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9\\s]", " ")
                .trim();
        if (normalized.isEmpty()) {
            return List.of();
        }
        return List.of(normalized.split("\\s+"));
    }

    private String truncate(String value, int maxLen) {
        if (value == null) {
            return "";
        }
        return value.length() <= maxLen ? value : value.substring(0, maxLen) + "...";
    }

    private double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    private double round(double value, int scale) {
        return BigDecimal.valueOf(value).setScale(scale, RoundingMode.HALF_UP).doubleValue();
    }
}
