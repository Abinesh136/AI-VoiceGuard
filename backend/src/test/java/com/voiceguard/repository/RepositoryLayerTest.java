package com.voiceguard.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;

import com.voiceguard.entity.CallEvent;
import com.voiceguard.entity.CallRecord;
import com.voiceguard.entity.FailureRecord;
import com.voiceguard.entity.InvestigationNote;
import com.voiceguard.entity.RcaReport;
import com.voiceguard.entity.WebhookLog;
import com.voiceguard.enums.CallStatus;
import com.voiceguard.enums.ComponentType;
import com.voiceguard.enums.EventStatus;
import com.voiceguard.enums.FailureCategory;
import com.voiceguard.enums.RcaStatus;
import com.voiceguard.enums.Severity;
import com.voiceguard.enums.WebhookDeliveryStatus;

@DataJpaTest
@ActiveProfiles("test")
class RepositoryLayerTest {

    @Autowired
    private CallRecordRepository callRecordRepository;

    @Autowired
    private CallEventRepository callEventRepository;

    @Autowired
    private WebhookLogRepository webhookLogRepository;

    @Autowired
    private FailureRecordRepository failureRecordRepository;

    @Autowired
    private RcaReportRepository rcaReportRepository;

    @Autowired
    private InvestigationNoteRepository investigationNoteRepository;

    @Test
    @DisplayName("Should persist CallRecord with child events, webhooks, failures, RCA report, and notes")
    void shouldPersistFullCallAggregateAndQueryRepositories() {
        LocalDateTime now = LocalDateTime.of(2026, 12, 11, 10, 0, 0);

        CallRecord call = new CallRecord();
        call.setCallId("CALL-SIM-0001");
        call.setAgentId("AGENT-FLIGHT-01");
        call.setCustomerRef("CUST-SYN-901");
        call.setCallStatus(CallStatus.FAILED);
        call.setLanguage("en-IN");
        call.setDurationSeconds(42);
        call.setTotalLatencyMs(1850L);
        call.setCallCost(new BigDecimal("0.0420"));
        call.setCallStartTime(now);
        call.setCallEndTime(now.plusSeconds(42));
        call.setFailureReason("ASR transcription mismatch");
        call.setReferenceTranscript("I want to cancel my flight.");
        call.setAsrTranscript("I want to book my flight.");
        call.setLlmResponse("Your flight booking is confirmed.");
        call.setSimulated(true);

        CallEvent asrEvent = new CallEvent();
        asrEvent.setEventId("EVT-0001");
        asrEvent.setComponent(ComponentType.ASR);
        asrEvent.setEventType("TRANSCRIPTION_COMPLETED");
        asrEvent.setEventStatus(EventStatus.WARNING);
        asrEvent.setLatencyMs(720L);
        asrEvent.setErrorCode("ASR_LOW_CONFIDENCE");
        asrEvent.setErrorMessage("Audio noise caused low confidence transcript");
        asrEvent.setEventTimestamp(now.plusSeconds(3));
        call.addEvent(asrEvent);

        WebhookLog webhook = new WebhookLog();
        webhook.setWebhookId("WH-0001");
        webhook.setDestinationEndpoint("https://crm.example.local/webhooks/call-ended");
        webhook.setHttpMethod("POST");
        webhook.setIdempotencyKey("IDEMP-CALL-SIM-0001");
        webhook.setHttpStatusCode(500);
        webhook.setDeliveryStatus(WebhookDeliveryStatus.FAILED);
        webhook.setRetryCount(2);
        webhook.setRequestTimestamp(now.plusSeconds(43));
        webhook.setResponseTimestamp(now.plusSeconds(44));
        webhook.setErrorDetails("HTTP 500 Internal Server Error from downstream CRM");
        call.addWebhookLog(webhook);

        FailureRecord failure = new FailureRecord();
        failure.setFailureId("FAIL-0001");
        failure.setComponent(ComponentType.ASR);
        failure.setFailureCategory(FailureCategory.ASR_FAILURE);
        failure.setSeverity(Severity.HIGH);
        failure.setErrorDescription("Generated ASR transcript differed from reference intent");
        failure.setAutomatedDetection(true);
        failure.setDetectionTimestamp(now.plusSeconds(45));
        failure.setInvestigationStatus(RcaStatus.OPEN);
        call.addFailure(failure);

        RcaReport report = new RcaReport();
        report.setReportId("RCA-0001");
        report.setProblemDescription("Customer intent to cancel was transcribed as booking.");
        report.setAffectedComponent(ComponentType.ASR);
        report.setFailureCategory(FailureCategory.ASR_FAILURE);
        report.setSuspectedRootCause("Suspected ASR misrecognition under background noise.");
        report.setSupportingEvidence("Reference vs ASR transcript mismatch + ASR_LOW_CONFIDENCE");
        report.setConfidenceScore(new BigDecimal("88.50"));
        report.setSeverity(Severity.HIGH);
        report.setCustomerImpact("Incorrect booking confirmation communicated to customer.");
        report.setRecommendedAction("Review audio quality, noise suppression, and ASR language model.");
        report.setResolutionStatus(RcaStatus.ROOT_CAUSE_IDENTIFIED);
        report.setHumanVerified(false);
        report.setInvestigationTimestamp(now.plusSeconds(50));

        InvestigationNote note = new InvestigationNote();
        note.setAuthor("analyst_demo");
        note.setNoteContent("Verified transcript mismatch in simulated call log.");
        note.setVerificationNote(true);
        report.addNote(note);

        call.addRcaReport(report);

        callRecordRepository.saveAndFlush(call);

        // Verify CallRecord & audit timestamps
        CallRecord savedCall = callRecordRepository.findByCallId("CALL-SIM-0001").orElseThrow();
        assertThat(savedCall.getId()).isNotNull();
        assertThat(savedCall.getCreatedAt()).isNotNull();
        assertThat(savedCall.getUpdatedAt()).isNotNull();
        assertThat(savedCall.isSimulated()).isTrue();

        // Verify search query
        Page<CallRecord> searchPage = callRecordRepository.searchCalls(
                CallStatus.FAILED, "AGENT-FLIGHT-01", "en-IN", null, null, "SIM-0001", PageRequest.of(0, 10));
        assertThat(searchPage.getTotalElements()).isEqualTo(1);

        // Verify child repositories
        List<CallEvent> events = callEventRepository.findByCallRecordCallIdOrderByEventTimestampAsc("CALL-SIM-0001");
        assertThat(events).hasSize(1);
        assertThat(events.get(0).getComponent()).isEqualTo(ComponentType.ASR);

        assertThat(webhookLogRepository.findByDeliveryStatusIn(
                List.of(WebhookDeliveryStatus.FAILED, WebhookDeliveryStatus.TIMEOUT),
                PageRequest.of(0, 10)).getTotalElements()).isEqualTo(1);

        assertThat(failureRecordRepository.findByFailureCategory(
                FailureCategory.ASR_FAILURE, PageRequest.of(0, 10)).getTotalElements()).isEqualTo(1);

        assertThat(rcaReportRepository.findByCallRecordCallIdOrderByInvestigationTimestampDesc("CALL-SIM-0001"))
                .hasSize(1);

        assertThat(investigationNoteRepository.findByRcaReportReportIdOrderByCreatedAtAsc("RCA-0001"))
                .hasSize(1);
    }
}
