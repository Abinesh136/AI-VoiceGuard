package com.voiceguard.rca;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import org.springframework.stereotype.Component;

import com.voiceguard.config.VoiceGuardProperties;
import com.voiceguard.entity.CallEvent;
import com.voiceguard.entity.CallRecord;
import com.voiceguard.entity.RcaReport;
import com.voiceguard.entity.WebhookLog;
import com.voiceguard.enums.CallStatus;
import com.voiceguard.enums.ComponentType;
import com.voiceguard.enums.EventStatus;
import com.voiceguard.enums.FailureCategory;
import com.voiceguard.enums.RcaStatus;
import com.voiceguard.enums.Severity;
import com.voiceguard.enums.WebhookDeliveryStatus;

/**
 * Evidence-based Root Cause Analysis (RCA) Engine (Module 5).
 * Orders pipeline events chronologically, identifies the earliest upstream fault,
 * correlates downstream symptoms (without misclassifying downstream errors as root causes),
 * calculates an evidence-weighted confidence score, and recommends corrective actions.
 */
@Component
public class RootCauseAnalyzer {

    private final VoiceGuardProperties properties;

    public RootCauseAnalyzer(VoiceGuardProperties properties) {
        this.properties = properties;
    }

    public RcaReport analyze(
            CallRecord call,
            List<CallEvent> rawEvents,
            List<WebhookLog> rawWebhooks) {

        List<CallEvent> events = rawEvents.stream()
                .sorted(Comparator.comparing(CallEvent::getEventTimestamp))
                .toList();

        List<WebhookLog> webhooks = rawWebhooks.stream()
                .sorted(Comparator.comparing(WebhookLog::getRequestTimestamp))
                .toList();

        List<String> evidence = new ArrayList<>();
        evidence.add("Call " + call.getCallId() + " status=" + call.getCallStatus()
                + ", totalLatencyMs=" + call.getTotalLatencyMs() + "ms, language=" + call.getLanguage() + ".");

        boolean transcriptMismatch = hasTranscriptMismatch(call);
        boolean speechDegraded = hasSpeechTelemetryDegradation(call);
        CallEvent earliestFaultEvent = findEarliestFaultEvent(events);
        WebhookLog failedWebhook = findFirstFailedWebhook(webhooks);

        appendSpeechTelemetryEvidence(call, evidence);

        ComponentType affectedComponent;
        FailureCategory category;
        Severity severity;
        String problemDescription;
        String suspectedCause;
        String customerImpact;
        String recommendation;
        double confidence = 45.0;

        if (transcriptMismatch || speechDegraded) {
            affectedComponent = ComponentType.ASR;
            category = FailureCategory.ASR_FAILURE;
            severity = Severity.HIGH;
            boolean lowSnr = call.getAudioSnrDb() != null
                    && call.getAudioSnrDb() < properties.getThresholds().getMinSnrDb();
            problemDescription = transcriptMismatch
                    ? "Customer intent was misrecognized during ASR transcription, causing an incorrect AI response."
                    : "Speech recognition telemetry fell below quality thresholds during live audio processing.";
            suspectedCause = lowSnr
                    ? "Suspected acoustic noise-induced ASR degradation (low SNR " + call.getAudioSnrDb()
                            + " dB; automated hypothesis requiring analyst verification)."
                    : "Suspected ASR transcription failure (automated hypothesis; requires analyst verification).";
            customerImpact = call.getLlmResponse() != null && !call.getLlmResponse().isBlank()
                    ? "Customer received an inaccurate response ('" + truncate(call.getLlmResponse(), 120) + "')."
                    : "Customer speech could not be reliably understood by the Voice AI pipeline.";
            recommendation = lowSnr
                    ? "Enable aggressive acoustic noise suppression, echo cancellation, and tune VAD silence thresholds for noisy callers."
                    : "Review audio quality, language detection, acoustic model calibration, and ASR domain vocabulary.";

            if (call.getReferenceTranscript() != null && !call.getReferenceTranscript().isBlank()) {
                evidence.add("Reference transcript: \"" + call.getReferenceTranscript() + "\"");
            }
            if (call.getAsrTranscript() != null && !call.getAsrTranscript().isBlank()) {
                evidence.add("Generated ASR transcript: \"" + call.getAsrTranscript() + "\"");
            }
            if (call.getLlmResponse() != null && !call.getLlmResponse().isBlank()) {
                evidence.add("Downstream LLM response: \"" + call.getLlmResponse()
                        + "\" (downstream reaction to corrupted ASR output, NOT an LLM root cause).");
            }
            confidence += transcriptMismatch ? 35.0 : 25.0;
            if (speechDegraded) {
                confidence += 8.0;
            }
            if (earliestFaultEvent != null && earliestFaultEvent.getComponent() == ComponentType.ASR) {
                evidence.add("Earliest ASR signal: " + formatEvent(earliestFaultEvent));
                confidence += 10.0;
            }
            correlateDownstreamEvents(events, webhooks, ComponentType.ASR, evidence);
        } else if (earliestFaultEvent != null) {
            affectedComponent = earliestFaultEvent.getComponent();
            category = mapComponentToCategory(affectedComponent);
            severity = earliestFaultEvent.getEventStatus() == EventStatus.TIMEOUT ? Severity.CRITICAL : Severity.HIGH;
            problemDescription = "Earliest pipeline failure detected in " + affectedComponent
                    + " during " + earliestFaultEvent.getEventType() + ".";
            suspectedCause = buildSuspectedCauseForComponent(affectedComponent, earliestFaultEvent);
            customerImpact = buildImpactForComponent(affectedComponent, call);
            recommendation = buildRecommendationForComponent(affectedComponent, earliestFaultEvent);

            evidence.add("Earliest chronological fault event: " + formatEvent(earliestFaultEvent));
            confidence += 25.0;
            if (earliestFaultEvent.getErrorCode() != null && !earliestFaultEvent.getErrorCode().isBlank()) {
                confidence += 15.0;
            }
            if (!events.isEmpty()) {
                confidence += 5.0;
            }
            correlateDownstreamEvents(events, webhooks, affectedComponent, evidence);
        } else if (failedWebhook != null) {
            affectedComponent = ComponentType.WEBHOOK;
            category = FailureCategory.WEBHOOK_FAILURE;
            severity = (failedWebhook.getHttpStatusCode() != null && failedWebhook.getHttpStatusCode() >= 500)
                    || failedWebhook.getDeliveryStatus() == WebhookDeliveryStatus.TIMEOUT
                    ? Severity.HIGH : Severity.MEDIUM;
            problemDescription = "Post-call webhook delivery failed for endpoint " + failedWebhook.getDestinationEndpoint() + ".";
            suspectedCause = "Suspected external webhook endpoint failure ("
                    + (failedWebhook.getHttpStatusCode() != null ? "HTTP " + failedWebhook.getHttpStatusCode() : failedWebhook.getDeliveryStatus())
                    + "). Upstream voice pipeline completed normally.";
            customerImpact = "Voice conversation finished, but downstream CRM/application sync failed.";
            recommendation = buildWebhookRecommendation(failedWebhook);

            evidence.add("All upstream ASR/LLM/TTS events succeeded prior to webhook dispatch.");
            evidence.add("Failed webhook " + failedWebhook.getWebhookId() + " status=" + failedWebhook.getDeliveryStatus()
                    + ", httpCode=" + failedWebhook.getHttpStatusCode()
                    + ", retries=" + failedWebhook.getRetryCount()
                    + ", details=" + failedWebhook.getErrorDetails());
            confidence += 40.0;
        } else if (call.getTotalLatencyMs() != null
                && call.getTotalLatencyMs() > properties.getThresholds().getHighLatencyMs()) {
            CallEvent slowest = events.stream()
                    .max(Comparator.comparingLong(e -> e.getLatencyMs() != null ? e.getLatencyMs() : 0L))
                    .orElse(null);
            affectedComponent = slowest != null ? slowest.getComponent() : ComponentType.PIPELINE;
            category = FailureCategory.HIGH_LATENCY;
            severity = Severity.MEDIUM;
            problemDescription = "Total call latency (" + call.getTotalLatencyMs() + "ms) exceeded configured threshold ("
                    + properties.getThresholds().getHighLatencyMs() + "ms).";
            suspectedCause = slowest != null
                    ? "Suspected latency bottleneck in " + slowest.getComponent() + " (" + slowest.getLatencyMs() + "ms)."
                    : "Suspected cumulative pipeline latency across Voice AI stages.";
            customerImpact = "Noticeable conversational pause degraded user experience.";
            recommendation = "Inspect model inference concurrency, regional endpoint routing, and streaming buffer sizes for "
                    + affectedComponent + ".";

            if (slowest != null) {
                evidence.add("Slowest pipeline stage: " + formatEvent(slowest));
                confidence += 30.0;
            } else {
                confidence += 15.0;
            }
        } else if (call.getCallStatus() == CallStatus.DROPPED) {
            affectedComponent = ComponentType.TELEPHONY;
            category = FailureCategory.TELEPHONY_FAILURE;
            severity = Severity.HIGH;
            problemDescription = "Call ended with DROPPED status without explicit component error logs.";
            suspectedCause = "Suspected carrier/SIP disconnection or customer hang-up before pipeline completion.";
            customerImpact = "Call terminated prematurely.";
            recommendation = "Inspect SIP trunk keep-alive logs, RTP packet loss, and carrier disconnect reason codes.";
            evidence.add("Call status is DROPPED; failureReason=" + call.getFailureReason());
            confidence += 20.0;
        } else {
            affectedComponent = ComponentType.PIPELINE;
            category = FailureCategory.UNKNOWN_FAILURE;
            severity = Severity.MEDIUM;
            problemDescription = "Insufficient telemetry to pinpoint a single failing component.";
            suspectedCause = "Suspected uninstrumented fault or missing pipeline event logs.";
            customerImpact = "Call outcome marked " + call.getCallStatus() + ".";
            recommendation = "Verify event ingestion coverage for ASR, LLM, TTS, Telephony, and Webhook stages.";
            evidence.add("Recorded event count=" + events.size() + ", webhook count=" + webhooks.size());
        }

        if (call.getFailureReason() != null && !call.getFailureReason().isBlank()) {
            evidence.add("Reported call failureReason: " + call.getFailureReason());
            confidence += 5.0;
        }

        double boundedConfidence = Math.min(96.0, Math.max(25.0, confidence));

        RcaReport report = new RcaReport();
        report.setReportId("RCA-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT));
        report.setCallRecord(call);
        report.setProblemDescription(problemDescription);
        report.setAffectedComponent(affectedComponent);
        report.setFailureCategory(category);
        report.setSuspectedRootCause(suspectedCause);
        report.setVerifiedRootCause(null);
        report.setSupportingEvidence(String.join("\n", evidence));
        report.setConfidenceScore(BigDecimal.valueOf(boundedConfidence).setScale(2, RoundingMode.HALF_UP));
        report.setSeverity(severity);
        report.setCustomerImpact(truncate(customerImpact, 500));
        report.setRecommendedAction(recommendation);
        report.setResolutionStatus(RcaStatus.ROOT_CAUSE_IDENTIFIED);
        report.setHumanVerified(false);
        report.setInvestigationTimestamp(LocalDateTime.now());
        return report;
    }

    private CallEvent findEarliestFaultEvent(List<CallEvent> chronologicalEvents) {
        for (CallEvent e : chronologicalEvents) {
            if (e.getEventStatus() == EventStatus.ERROR || e.getEventStatus() == EventStatus.TIMEOUT) {
                return e;
            }
            if (e.getEventStatus() == EventStatus.WARNING
                    && e.getErrorCode() != null && !e.getErrorCode().isBlank()) {
                return e;
            }
        }
        return null;
    }

    private WebhookLog findFirstFailedWebhook(List<WebhookLog> webhooks) {
        for (WebhookLog wh : webhooks) {
            if (wh.getDeliveryStatus() == WebhookDeliveryStatus.FAILED
                    || wh.getDeliveryStatus() == WebhookDeliveryStatus.TIMEOUT
                    || (wh.getHttpStatusCode() != null && wh.getHttpStatusCode() >= 400)) {
                return wh;
            }
        }
        return null;
    }

    private void correlateDownstreamEvents(
            List<CallEvent> events,
            List<WebhookLog> webhooks,
            ComponentType rootComponent,
            List<String> evidence) {
        for (CallEvent e : events) {
            if (e.getComponent() != rootComponent
                    && (e.getEventStatus() == EventStatus.ERROR || e.getEventStatus() == EventStatus.TIMEOUT)) {
                evidence.add("Correlated downstream error in " + e.getComponent()
                        + " (" + e.getEventType() + ") treated as downstream symptom of " + rootComponent + " fault.");
            }
        }
        if (rootComponent != ComponentType.WEBHOOK) {
            for (WebhookLog wh : webhooks) {
                if (wh.getDeliveryStatus() != WebhookDeliveryStatus.SUCCESS) {
                    evidence.add("Correlated downstream webhook failure (" + wh.getWebhookId()
                            + ", HTTP " + wh.getHttpStatusCode() + ") occurred after upstream " + rootComponent + " issue.");
                }
            }
        }
    }

    private boolean hasSpeechTelemetryDegradation(CallRecord call) {
        VoiceGuardProperties.Thresholds t = properties.getThresholds();
        boolean highWer = call.getWordErrorRate() != null && call.getWordErrorRate() > t.getWordErrorRateMax();
        boolean lowConf = call.getAsrConfidence() != null && call.getAsrConfidence() < t.getAsrConfidenceMin();
        return highWer || lowConf;
    }

    private void appendSpeechTelemetryEvidence(CallRecord call, List<String> evidence) {
        List<String> metrics = new ArrayList<>();
        if (call.getWordErrorRate() != null) {
            metrics.add(String.format(Locale.ROOT, "WER=%.1f%%", call.getWordErrorRate() * 100.0));
        }
        if (call.getAsrConfidence() != null) {
            metrics.add(String.format(Locale.ROOT, "asrConfidence=%.0f%%", call.getAsrConfidence() * 100.0));
        }
        if (call.getAudioSnrDb() != null) {
            metrics.add(String.format(Locale.ROOT, "audioSnr=%.1f dB", call.getAudioSnrDb()));
        }
        if (call.getDetectedIntent() != null && !call.getDetectedIntent().isBlank()) {
            metrics.add("detectedIntent=" + call.getDetectedIntent());
        }
        if (!metrics.isEmpty()) {
            evidence.add("Speech Processing Telemetry: " + String.join(", ", metrics) + ".");
        }
    }

    private boolean hasTranscriptMismatch(CallRecord call) {
        if (call.getReferenceTranscript() == null || call.getReferenceTranscript().isBlank()
                || call.getAsrTranscript() == null || call.getAsrTranscript().isBlank()) {
            return false;
        }
        String ref = call.getReferenceTranscript().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9\\s]", "").trim();
        String asr = call.getAsrTranscript().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9\\s]", "").trim();
        return !ref.equals(asr);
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

    private String buildSuspectedCauseForComponent(ComponentType component, CallEvent event) {
        String code = event.getErrorCode() != null ? " [" + event.getErrorCode() + "]" : "";
        return switch (component) {
            case ASR -> "Suspected ASR engine failure" + code + ": " + safeMsg(event.getErrorMessage());
            case LLM -> "Suspected LLM inference/timeout failure" + code + ": " + safeMsg(event.getErrorMessage());
            case TTS -> "Suspected TTS audio synthesis failure" + code + ": " + safeMsg(event.getErrorMessage());
            case TELEPHONY -> "Suspected Telephony SIP/media disconnection" + code + ": " + safeMsg(event.getErrorMessage());
            case WEBHOOK -> "Suspected Webhook delivery failure" + code + ": " + safeMsg(event.getErrorMessage());
            case PIPELINE -> "Suspected pipeline orchestration error" + code + ": " + safeMsg(event.getErrorMessage());
        };
    }

    private String buildImpactForComponent(ComponentType component, CallRecord call) {
        return switch (component) {
            case ASR -> "Customer speech could not be transcribed accurately, blocking correct intent resolution.";
            case LLM -> "AI agent failed to generate a timely valid response during " + call.getLanguage() + " session.";
            case TTS -> "Customer experienced silence or audio dropout when playing back the AI response.";
            case TELEPHONY -> "Phone connection terminated unexpectedly at " + call.getDurationSeconds() + "s.";
            case WEBHOOK -> "External application missed post-call webhook notification.";
            case PIPELINE -> "Call failed during pipeline execution.";
        };
    }

    private String buildRecommendationForComponent(ComponentType component, CallEvent event) {
        return switch (component) {
            case ASR -> "Review audio quality, VAD silence thresholds, language detection, and ASR model endpoint health.";
            case LLM -> "Check LLM provider latency/rate limits, reduce prompt token bloat, and configure fallback model routing.";
            case TTS -> "Verify TTS voice synthesis quota, streaming chunk timeout, and fallback voice provider.";
            case TELEPHONY -> "Inspect SIP trunk error codes, carrier jitter/packet loss, and WebSocket media bridge logs.";
            case WEBHOOK -> "Inspect destination endpoint availability, auth headers, and idempotency-safe retry policies.";
            case PIPELINE -> "Audit pipeline orchestration logs around timestamp " + event.getEventTimestamp() + ".";
        };
    }

    private String buildWebhookRecommendation(WebhookLog wh) {
        Integer code = wh.getHttpStatusCode();
        if (code == null || wh.getDeliveryStatus() == WebhookDeliveryStatus.TIMEOUT) {
            return "Increase webhook connection timeout, verify network routing, and retry only with an idempotency key.";
        }
        if (code == 400) {
            return "Inspect webhook JSON payload schema against the destination API contract (HTTP 400 Bad Request).";
        }
        if (code == 401 || code == 403) {
            return "Rotate or verify API bearer token / HMAC signature secret for endpoint " + wh.getDestinationEndpoint() + ".";
        }
        if (code == 404) {
            return "Verify configured webhook URL path; target endpoint returned HTTP 404 Not Found.";
        }
        return "Coordinate with downstream service owner for HTTP 5xx recovery and replay idempotent events.";
    }

    private String formatEvent(CallEvent e) {
        return e.getEventTimestamp() + " | " + e.getComponent() + " | " + e.getEventType()
                + " | status=" + e.getEventStatus() + " | latency=" + e.getLatencyMs() + "ms"
                + (e.getErrorCode() != null ? " | code=" + e.getErrorCode() : "");
    }

    private String safeMsg(String msg) {
        return (msg == null || msg.isBlank()) ? "No error message recorded" : msg;
    }

    private String truncate(String val, int maxLen) {
        if (val == null) {
            return "";
        }
        return val.length() <= maxLen ? val : val.substring(0, maxLen - 3) + "...";
    }
}
