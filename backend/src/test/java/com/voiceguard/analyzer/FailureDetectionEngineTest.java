package com.voiceguard.analyzer;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.voiceguard.config.VoiceGuardProperties;
import com.voiceguard.entity.CallEvent;
import com.voiceguard.entity.CallRecord;
import com.voiceguard.entity.FailureRecord;
import com.voiceguard.entity.WebhookLog;
import com.voiceguard.enums.CallStatus;
import com.voiceguard.enums.ComponentType;
import com.voiceguard.enums.EventStatus;
import com.voiceguard.enums.FailureCategory;
import com.voiceguard.enums.Severity;
import com.voiceguard.enums.WebhookDeliveryStatus;

class FailureDetectionEngineTest {

    private FailureDetectionEngine engine;

    @BeforeEach
    void setUp() {
        VoiceGuardProperties properties = new VoiceGuardProperties();
        properties.getThresholds().setHighLatencyMs(1500L);
        properties.getThresholds().setAsrLatencyMs(600L);
        properties.getThresholds().setLlmLatencyMs(800L);
        properties.getThresholds().setTtsLatencyMs(500L);
        properties.getThresholds().setWebhookMaxRetries(2);
        engine = new FailureDetectionEngine(properties);
    }

    @Test
    @DisplayName("Healthy call with normal latencies and successful events should produce zero failures")
    void shouldNotFlagHealthyCall() {
        CallRecord call = baseCall("CALL-OK-1", CallStatus.SUCCESS, 720L);
        call.setReferenceTranscript("I want to check my booking.");
        call.setAsrTranscript("I want to check my booking.");

        List<CallEvent> events = List.of(
                event("EVT-1", ComponentType.ASR, EventStatus.SUCCESS, 200L, null),
                event("EVT-2", ComponentType.LLM, EventStatus.SUCCESS, 320L, null),
                event("EVT-3", ComponentType.TTS, EventStatus.SUCCESS, 200L, null)
        );
        WebhookLog okWebhook = webhook("WH-1", 200, WebhookDeliveryStatus.SUCCESS, 0);

        List<FailureRecord> failures = engine.evaluate(call, events, List.of(okWebhook));
        assertThat(failures).isEmpty();
    }

    @Test
    @DisplayName("Should detect ASR mismatch, LLM timeout, high latency, and webhook HTTP 500")
    void shouldDetectMultipleFailureCategories() {
        CallRecord call = baseCall("CALL-ERR-1", CallStatus.FAILED, 2400L);
        call.setReferenceTranscript("I want to cancel my flight.");
        call.setAsrTranscript("I want to book my flight.");

        CallEvent asrWarning = event("EVT-ASR", ComponentType.ASR, EventStatus.WARNING, 450L, "ASR_LOW_CONF");
        CallEvent llmTimeout = event("EVT-LLM", ComponentType.LLM, EventStatus.TIMEOUT, 2100L, "LLM_TIMEOUT");
        WebhookLog failedWh = webhook("WH-500", 500, WebhookDeliveryStatus.FAILED, 3);

        List<FailureRecord> failures = engine.evaluate(call, List.of(asrWarning, llmTimeout), List.of(failedWh));

        assertThat(failures).extracting(FailureRecord::getFailureCategory)
                .containsExactlyInAnyOrder(
                        FailureCategory.ASR_FAILURE,
                        FailureCategory.LLM_FAILURE,
                        FailureCategory.WEBHOOK_FAILURE,
                        FailureCategory.HIGH_LATENCY
                );
        assertThat(failures)
                .filteredOn(f -> f.getFailureCategory() == FailureCategory.LLM_FAILURE)
                .first()
                .extracting(FailureRecord::getSeverity)
                .isEqualTo(Severity.CRITICAL);
    }

    @Test
    @DisplayName("Dropped call with empty events should flag TELEPHONY_FAILURE")
    void shouldDetectTelephonyDrop() {
        CallRecord call = baseCall("CALL-DROP-1", CallStatus.DROPPED, 500L);
        call.setFailureReason("Carrier SIP BYE received prematurely");

        List<FailureRecord> failures = engine.evaluate(call, List.of(), List.of());

        assertThat(failures).hasSize(1);
        assertThat(failures.get(0).getFailureCategory()).isEqualTo(FailureCategory.TELEPHONY_FAILURE);
        assertThat(failures.get(0).getComponent()).isEqualTo(ComponentType.TELEPHONY);
    }

    private CallRecord baseCall(String callId, CallStatus status, long totalLatency) {
        CallRecord call = new CallRecord();
        call.setCallId(callId);
        call.setAgentId("AGENT-01");
        call.setCustomerRef("CUST-SYN-101");
        call.setCallStatus(status);
        call.setLanguage("en-IN");
        call.setDurationSeconds(60);
        call.setTotalLatencyMs(totalLatency);
        call.setCallCost(new BigDecimal("0.0500"));
        call.setCallStartTime(LocalDateTime.of(2026, 12, 11, 10, 0, 0));
        return call;
    }

    private CallEvent event(String id, ComponentType comp, EventStatus status, long latency, String code) {
        CallEvent e = new CallEvent();
        e.setEventId(id);
        e.setComponent(comp);
        e.setEventType("STAGE_EXECUTION");
        e.setEventStatus(status);
        e.setLatencyMs(latency);
        e.setErrorCode(code);
        e.setEventTimestamp(LocalDateTime.of(2026, 12, 11, 10, 0, 5));
        return e;
    }

    private WebhookLog webhook(String id, int httpCode, WebhookDeliveryStatus status, int retries) {
        WebhookLog wh = new WebhookLog();
        wh.setWebhookId(id);
        wh.setDestinationEndpoint("https://sim-crm.voiceguard.local/webhook");
        wh.setHttpMethod("POST");
        wh.setHttpStatusCode(httpCode);
        wh.setDeliveryStatus(status);
        wh.setRetryCount(retries);
        wh.setRequestTimestamp(LocalDateTime.of(2026, 12, 11, 10, 1, 0));
        return wh;
    }
}
