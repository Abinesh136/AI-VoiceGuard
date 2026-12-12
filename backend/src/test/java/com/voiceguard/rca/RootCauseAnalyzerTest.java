package com.voiceguard.rca;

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
import com.voiceguard.entity.RcaReport;
import com.voiceguard.entity.WebhookLog;
import com.voiceguard.enums.CallStatus;
import com.voiceguard.enums.ComponentType;
import com.voiceguard.enums.EventStatus;
import com.voiceguard.enums.FailureCategory;
import com.voiceguard.enums.RcaStatus;
import com.voiceguard.enums.WebhookDeliveryStatus;

class RootCauseAnalyzerTest {

    private RootCauseAnalyzer analyzer;

    @BeforeEach
    void setUp() {
        analyzer = new RootCauseAnalyzer(new VoiceGuardProperties());
    }

    @Test
    @DisplayName("ASR transcript mismatch should pinpoint ASR and NOT misclassify downstream LLM response")
    void shouldIdentifyAsrMismatchAndNotBlameLlm() {
        LocalDateTime base = LocalDateTime.of(2026, 12, 11, 10, 0, 0);
        CallRecord call = new CallRecord();
        call.setCallId("CALL-ASR-1");
        call.setAgentId("AGENT-FLIGHT-01");
        call.setCustomerRef("CUST-SYN-202");
        call.setCallStatus(CallStatus.FAILED);
        call.setLanguage("en-IN");
        call.setDurationSeconds(45);
        call.setTotalLatencyMs(980L);
        call.setCallCost(new BigDecimal("0.0400"));
        call.setCallStartTime(base);
        call.setReferenceTranscript("I want to cancel my flight.");
        call.setAsrTranscript("I want to book my flight.");
        call.setLlmResponse("Your flight booking is confirmed.");

        CallEvent asr = event("EVT-ASR", ComponentType.ASR, EventStatus.WARNING, 450L, "ASR_LOW_CONF", base.plusSeconds(1));
        CallEvent llm = event("EVT-LLM", ComponentType.LLM, EventStatus.SUCCESS, 310L, null, base.plusSeconds(3));

        RcaReport report = analyzer.analyze(call, List.of(llm, asr), List.of());

        assertThat(report.getAffectedComponent()).isEqualTo(ComponentType.ASR);
        assertThat(report.getFailureCategory()).isEqualTo(FailureCategory.ASR_FAILURE);
        assertThat(report.getResolutionStatus()).isEqualTo(RcaStatus.ROOT_CAUSE_IDENTIFIED);
        assertThat(report.isHumanVerified()).isFalse();
        assertThat(report.getVerifiedRootCause()).isNull();
        assertThat(report.getSupportingEvidence()).contains("NOT an LLM root cause");
        assertThat(report.getConfidenceScore()).isGreaterThanOrEqualTo(new BigDecimal("80.00"));
    }

    @Test
    @DisplayName("Chronological earliest LLM timeout should correlate downstream TTS error as symptom")
    void shouldIdentifyEarliestFaultAndCorrelateDownstream() {
        LocalDateTime base = LocalDateTime.of(2026, 12, 11, 11, 0, 0);
        CallRecord call = new CallRecord();
        call.setCallId("CALL-LLM-1");
        call.setAgentId("AGENT-SUPPORT-02");
        call.setCustomerRef("CUST-SYN-303");
        call.setCallStatus(CallStatus.FAILED);
        call.setLanguage("en-US");
        call.setDurationSeconds(22);
        call.setTotalLatencyMs(2500L);
        call.setCallCost(new BigDecimal("0.0200"));
        call.setCallStartTime(base);

        // Pass events out of order to verify chronological sorting
        CallEvent ttsDownstream = event("EVT-TTS", ComponentType.TTS, EventStatus.ERROR, 20L, "TTS_ABORTED", base.plusSeconds(6));
        CallEvent llmTimeout = event("EVT-LLM", ComponentType.LLM, EventStatus.TIMEOUT, 2200L, "LLM_GATEWAY_TIMEOUT", base.plusSeconds(4));
        CallEvent asrOk = event("EVT-ASR", ComponentType.ASR, EventStatus.SUCCESS, 200L, null, base.plusSeconds(1));

        RcaReport report = analyzer.analyze(call, List.of(ttsDownstream, llmTimeout, asrOk), List.of());

        assertThat(report.getAffectedComponent()).isEqualTo(ComponentType.LLM);
        assertThat(report.getFailureCategory()).isEqualTo(FailureCategory.LLM_FAILURE);
        assertThat(report.getSupportingEvidence()).contains("Correlated downstream error in TTS");
    }

    @Test
    @DisplayName("Post-call webhook 500 failure with healthy pipeline should identify WEBHOOK_FAILURE")
    void shouldIdentifyWebhookFailureWhenUpstreamHealthy() {
        LocalDateTime base = LocalDateTime.of(2026, 12, 11, 12, 0, 0);
        CallRecord call = new CallRecord();
        call.setCallId("CALL-WH-1");
        call.setAgentId("AGENT-BILLING-03");
        call.setCustomerRef("CUST-SYN-404");
        call.setCallStatus(CallStatus.SUCCESS);
        call.setLanguage("en-IN");
        call.setDurationSeconds(65);
        call.setTotalLatencyMs(720L);
        call.setCallCost(new BigDecimal("0.0550"));
        call.setCallStartTime(base);

        CallEvent asrOk = event("EVT-ASR", ComponentType.ASR, EventStatus.SUCCESS, 200L, null, base.plusSeconds(1));
        WebhookLog failedWh = new WebhookLog();
        failedWh.setWebhookId("WH-ERR-1");
        failedWh.setDestinationEndpoint("https://sim-crm.voiceguard.local/hooks");
        failedWh.setHttpMethod("POST");
        failedWh.setHttpStatusCode(500);
        failedWh.setDeliveryStatus(WebhookDeliveryStatus.FAILED);
        failedWh.setRetryCount(2);
        failedWh.setRequestTimestamp(base.plusSeconds(66));
        failedWh.setErrorDetails("500 Internal Server Error");

        RcaReport report = analyzer.analyze(call, List.of(asrOk), List.of(failedWh));

        assertThat(report.getAffectedComponent()).isEqualTo(ComponentType.WEBHOOK);
        assertThat(report.getFailureCategory()).isEqualTo(FailureCategory.WEBHOOK_FAILURE);
        assertThat(report.getSuspectedRootCause()).contains("HTTP 500");
    }

    private CallEvent event(String id, ComponentType comp, EventStatus status, long latency, String code, LocalDateTime ts) {
        CallEvent e = new CallEvent();
        e.setEventId(id);
        e.setComponent(comp);
        e.setEventType("STAGE");
        e.setEventStatus(status);
        e.setLatencyMs(latency);
        e.setErrorCode(code);
        e.setEventTimestamp(ts);
        return e;
    }
}
