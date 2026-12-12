package com.voiceguard.analyzer;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

import org.springframework.stereotype.Component;

import com.voiceguard.config.VoiceGuardProperties;
import com.voiceguard.entity.CallEvent;
import com.voiceguard.entity.CallRecord;
import com.voiceguard.entity.FailureRecord;
import com.voiceguard.entity.WebhookLog;
import com.voiceguard.enums.CallStatus;
import com.voiceguard.enums.ComponentType;
import com.voiceguard.enums.EventStatus;
import com.voiceguard.enums.FailureCategory;
import com.voiceguard.enums.RcaStatus;
import com.voiceguard.enums.Severity;
import com.voiceguard.enums.WebhookDeliveryStatus;

/**
 * Rule-based Failure Detection Engine (Module 3).
 * Evaluates event statuses, error codes, transcript mismatches, webhook HTTP outcomes,
 * latency thresholds, and missing pipeline stages to detect real failures without
 * falsely flagging healthy events.
 */
@Component
public class FailureDetectionEngine {

    private final VoiceGuardProperties properties;

    public FailureDetectionEngine(VoiceGuardProperties properties) {
        this.properties = properties;
    }

    public List<FailureRecord> evaluate(
            CallRecord call,
            List<CallEvent> events,
            List<WebhookLog> webhooks) {

        List<FailureRecord> detected = new ArrayList<>();
        Set<FailureCategory> recordedCategories = EnumSet.noneOf(FailureCategory.class);
        LocalDateTime now = LocalDateTime.now();

        // 1. Inspect component events for errors, timeouts, and per-stage latency spikes
        for (CallEvent event : events) {
            if (isFailureEvent(event)) {
                FailureCategory category = mapComponentToCategory(event.getComponent());
                if (recordedCategories.add(category)) {
                    Severity severity = determineEventSeverity(call, event);
                    String desc = buildEventDescription(event);
                    detected.add(buildFailure(call, event.getComponent(), category, severity, desc,
                            event.getEventTimestamp() != null ? event.getEventTimestamp() : now));
                }
            } else if (exceedsComponentLatency(event) && recordedCategories.add(FailureCategory.HIGH_LATENCY)) {
                String desc = String.format("%s latency %d ms exceeded configured threshold",
                        event.getComponent(), event.getLatencyMs());
                detected.add(buildFailure(call, event.getComponent(), FailureCategory.HIGH_LATENCY,
                        Severity.MEDIUM, desc,
                        event.getEventTimestamp() != null ? event.getEventTimestamp() : now));
            }
        }

        // 2. Check ASR vs Reference transcript mismatch and quantitative Speech Processing metrics (WER / confidence / SNR)
        if (hasTranscriptMismatch(call) && recordedCategories.add(FailureCategory.ASR_FAILURE)) {
            String werDetail = call.getWordErrorRate() != null
                    ? String.format(Locale.ROOT, " (WER=%.1f%%)", call.getWordErrorRate() * 100.0)
                    : "";
            String desc = String.format("ASR transcript mismatch%s: expected '%s' but got '%s'",
                    werDetail,
                    truncate(call.getReferenceTranscript(), 100),
                    truncate(call.getAsrTranscript(), 100));
            detected.add(buildFailure(call, ComponentType.ASR, FailureCategory.ASR_FAILURE,
                    Severity.HIGH, desc, call.getCallStartTime()));
        } else if (hasDegradedSpeechMetrics(call) && recordedCategories.add(FailureCategory.ASR_FAILURE)) {
            Severity severity = isSevereSpeechDegradation(call) ? Severity.HIGH : Severity.MEDIUM;
            String desc = buildSpeechMetricFailureDescription(call);
            detected.add(buildFailure(call, ComponentType.ASR, FailureCategory.ASR_FAILURE,
                    severity, desc, call.getCallStartTime()));
        }

        // 3. Check Telephony disconnection when call status is DROPPED
        if (call.getCallStatus() == CallStatus.DROPPED
                && recordedCategories.add(FailureCategory.TELEPHONY_FAILURE)) {
            String desc = call.getFailureReason() != null && !call.getFailureReason().isBlank()
                    ? call.getFailureReason()
                    : "Call dropped unexpectedly during telephony session";
            detected.add(buildFailure(call, ComponentType.TELEPHONY, FailureCategory.TELEPHONY_FAILURE,
                    Severity.HIGH, desc,
                    call.getCallEndTime() != null ? call.getCallEndTime() : call.getCallStartTime()));
        }

        // 4. Inspect Webhook logs for HTTP 4xx/5xx, timeouts, or repeated delivery failures
        for (WebhookLog wh : webhooks) {
            if (isWebhookFailure(wh) && recordedCategories.add(FailureCategory.WEBHOOK_FAILURE)) {
                Severity severity = (wh.getRetryCount() != null && wh.getRetryCount() >= properties.getThresholds().getWebhookMaxRetries())
                        || (wh.getHttpStatusCode() != null && wh.getHttpStatusCode() >= 500)
                        ? Severity.HIGH
                        : Severity.MEDIUM;
                String desc = buildWebhookDescription(wh);
                detected.add(buildFailure(call, ComponentType.WEBHOOK, FailureCategory.WEBHOOK_FAILURE,
                        severity, desc, wh.getRequestTimestamp()));
            }
        }

        // 5. Overall call high-latency threshold check
        long highLatencyThreshold = properties.getThresholds().getHighLatencyMs();
        if (call.getTotalLatencyMs() != null && call.getTotalLatencyMs() > highLatencyThreshold
                && recordedCategories.add(FailureCategory.HIGH_LATENCY)) {
            Severity severity = call.getTotalLatencyMs() > highLatencyThreshold * 2 ? Severity.HIGH : Severity.MEDIUM;
            String desc = String.format("Total call latency %d ms exceeded threshold (%d ms)",
                    call.getTotalLatencyMs(), highLatencyThreshold);
            detected.add(buildFailure(call, ComponentType.PIPELINE, FailureCategory.HIGH_LATENCY,
                    severity, desc, call.getCallStartTime()));
        }

        // 6. Missing or incomplete pipeline events when call failed without explicit error events
        if ((call.getCallStatus() == CallStatus.FAILED || call.getCallStatus() == CallStatus.DROPPED)
                && detected.isEmpty()) {
            String desc = events.isEmpty()
                    ? "Call marked " + call.getCallStatus() + " with missing pipeline events"
                    : "Incomplete pipeline execution for failed call: "
                            + (call.getFailureReason() != null ? call.getFailureReason() : "Unknown cause");
            detected.add(buildFailure(call, ComponentType.PIPELINE, FailureCategory.UNKNOWN_FAILURE,
                    Severity.MEDIUM, desc, call.getCallStartTime()));
        }

        return detected;
    }

    private boolean isFailureEvent(CallEvent event) {
        if (event.getEventStatus() == EventStatus.ERROR || event.getEventStatus() == EventStatus.TIMEOUT) {
            return true;
        }
        if (event.getEventStatus() == EventStatus.WARNING
                && event.getErrorCode() != null && !event.getErrorCode().isBlank()) {
            String code = event.getErrorCode().toUpperCase(Locale.ROOT);
            return code.contains("FAIL") || code.contains("ERR") || code.contains("MISMATCH") || code.contains("DROP");
        }
        return false;
    }

    private boolean exceedsComponentLatency(CallEvent event) {
        if (event.getLatencyMs() == null) {
            return false;
        }
        VoiceGuardProperties.Thresholds t = properties.getThresholds();
        return switch (event.getComponent()) {
            case ASR -> event.getLatencyMs() > t.getAsrLatencyMs();
            case LLM -> event.getLatencyMs() > t.getLlmLatencyMs();
            case TTS -> event.getLatencyMs() > t.getTtsLatencyMs();
            default -> event.getLatencyMs() > t.getHighLatencyMs();
        };
    }

    private boolean hasTranscriptMismatch(CallRecord call) {
        if (call.getReferenceTranscript() == null || call.getReferenceTranscript().isBlank()
                || call.getAsrTranscript() == null || call.getAsrTranscript().isBlank()) {
            return false;
        }
        String ref = normalizeText(call.getReferenceTranscript());
        String asr = normalizeText(call.getAsrTranscript());
        if (ref.equals(asr)) {
            return false;
        }
        // Detect critical intent inversion or low word overlap
        if ((ref.contains("cancel") && asr.contains("book"))
                || (ref.contains("refund") && asr.contains("renew"))
                || (ref.contains("block") && asr.contains("activate"))) {
            return true;
        }
        return calculateWordOverlap(ref, asr) < 0.70;
    }

    private double calculateWordOverlap(String ref, String asr) {
        String[] refWords = ref.split("\\s+");
        Set<String> asrSet = Set.of(asr.split("\\s+"));
        if (refWords.length == 0) {
            return 1.0;
        }
        long matches = 0;
        for (String w : refWords) {
            if (asrSet.contains(w)) {
                matches++;
            }
        }
        return (double) matches / refWords.length;
    }

    private boolean hasDegradedSpeechMetrics(CallRecord call) {
        VoiceGuardProperties.Thresholds t = properties.getThresholds();
        boolean highWer = call.getWordErrorRate() != null && call.getWordErrorRate() > t.getWordErrorRateMax();
        boolean lowConfidence = call.getAsrConfidence() != null && call.getAsrConfidence() < t.getAsrConfidenceMin();
        return highWer || lowConfidence;
    }

    private boolean isSevereSpeechDegradation(CallRecord call) {
        boolean severeWer = call.getWordErrorRate() != null && call.getWordErrorRate() > 0.40;
        boolean severeConf = call.getAsrConfidence() != null && call.getAsrConfidence() < 0.50;
        boolean severeSnr = call.getAudioSnrDb() != null
                && call.getAudioSnrDb() < properties.getThresholds().getMinSnrDb();
        return severeWer || severeConf || severeSnr;
    }

    private String buildSpeechMetricFailureDescription(CallRecord call) {
        List<String> parts = new ArrayList<>();
        if (call.getWordErrorRate() != null) {
            parts.add(String.format(Locale.ROOT, "WER=%.1f%%", call.getWordErrorRate() * 100.0));
        }
        if (call.getAsrConfidence() != null) {
            parts.add(String.format(Locale.ROOT, "confidence=%.0f%%", call.getAsrConfidence() * 100.0));
        }
        if (call.getAudioSnrDb() != null) {
            parts.add(String.format(Locale.ROOT, "SNR=%.1f dB", call.getAudioSnrDb()));
        }
        return "Speech processing quality degraded (" + String.join(", ", parts) + ")";
    }

    private String normalizeText(String text) {
        return text.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9\\s]", "").trim();
    }

    private boolean isWebhookFailure(WebhookLog wh) {
        if (wh.getDeliveryStatus() == WebhookDeliveryStatus.FAILED
                || wh.getDeliveryStatus() == WebhookDeliveryStatus.TIMEOUT) {
            return true;
        }
        return wh.getHttpStatusCode() != null && wh.getHttpStatusCode() >= 400;
    }

    private FailureCategory mapComponentToCategory(ComponentType component) {
        return switch (component) {
            case ASR -> FailureCategory.ASR_FAILURE;
            case LLM -> FailureCategory.LLM_FAILURE;
            case TTS -> FailureCategory.TTS_FAILURE;
            case TELEPHONY -> FailureCategory.TELEPHONY_FAILURE;
            case WEBHOOK -> FailureCategory.WEBHOOK_FAILURE;
            case PIPELINE -> FailureCategory.UNKNOWN_FAILURE;
        };
    }

    private Severity determineEventSeverity(CallRecord call, CallEvent event) {
        if (call.getCallStatus() == CallStatus.FAILED || call.getCallStatus() == CallStatus.DROPPED) {
            return event.getEventStatus() == EventStatus.TIMEOUT ? Severity.CRITICAL : Severity.HIGH;
        }
        return Severity.MEDIUM;
    }

    private String buildEventDescription(CallEvent event) {
        StringBuilder sb = new StringBuilder();
        sb.append(event.getComponent()).append(" ").append(event.getEventType());
        if (event.getErrorCode() != null && !event.getErrorCode().isBlank()) {
            sb.append(" [").append(event.getErrorCode()).append("]");
        }
        if (event.getErrorMessage() != null && !event.getErrorMessage().isBlank()) {
            sb.append(": ").append(event.getErrorMessage());
        }
        return truncate(sb.toString(), 480);
    }

    private String buildWebhookDescription(WebhookLog wh) {
        String statusText = wh.getHttpStatusCode() != null ? "HTTP " + wh.getHttpStatusCode() : wh.getDeliveryStatus().name();
        String details = wh.getErrorDetails() != null ? wh.getErrorDetails() : "Webhook delivery failed";
        return truncate(String.format("%s to %s (retries=%d): %s",
                statusText, wh.getDestinationEndpoint(), wh.getRetryCount(), details), 480);
    }

    private FailureRecord buildFailure(
            CallRecord call,
            ComponentType component,
            FailureCategory category,
            Severity severity,
            String description,
            LocalDateTime timestamp) {
        FailureRecord failure = new FailureRecord();
        failure.setFailureId("FAIL-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT));
        failure.setCallRecord(call);
        failure.setComponent(component);
        failure.setFailureCategory(category);
        failure.setSeverity(severity);
        failure.setErrorDescription(truncate(description, 500));
        failure.setAutomatedDetection(true);
        failure.setDetectionTimestamp(timestamp != null ? timestamp : LocalDateTime.now());
        failure.setInvestigationStatus(RcaStatus.OPEN);
        return failure;
    }

    private String truncate(String value, int maxLen) {
        if (value == null) {
            return "";
        }
        return value.length() <= maxLen ? value : value.substring(0, maxLen - 3) + "...";
    }
}
