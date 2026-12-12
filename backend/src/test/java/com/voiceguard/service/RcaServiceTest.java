package com.voiceguard.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.voiceguard.dto.InvestigationNoteRequest;
import com.voiceguard.dto.InvestigationNoteResponse;
import com.voiceguard.dto.RcaReportResponse;
import com.voiceguard.dto.RcaStatusUpdateRequest;
import com.voiceguard.entity.CallRecord;
import com.voiceguard.entity.FailureRecord;
import com.voiceguard.entity.InvestigationNote;
import com.voiceguard.entity.RcaReport;
import com.voiceguard.enums.CallStatus;
import com.voiceguard.enums.ComponentType;
import com.voiceguard.enums.FailureCategory;
import com.voiceguard.enums.RcaStatus;
import com.voiceguard.enums.Severity;
import com.voiceguard.rca.RootCauseAnalyzer;
import com.voiceguard.report.PdfReportExporter;
import com.voiceguard.repository.CallEventRepository;
import com.voiceguard.repository.CallRecordRepository;
import com.voiceguard.repository.FailureRecordRepository;
import com.voiceguard.repository.InvestigationNoteRepository;
import com.voiceguard.repository.RcaReportRepository;
import com.voiceguard.repository.WebhookLogRepository;

@ExtendWith(MockitoExtension.class)
class RcaServiceTest {

    @Mock
    private RootCauseAnalyzer rootCauseAnalyzer;

    @Mock
    private CallRecordRepository callRecordRepository;

    @Mock
    private CallEventRepository callEventRepository;

    @Mock
    private WebhookLogRepository webhookLogRepository;

    @Mock
    private FailureRecordRepository failureRecordRepository;

    @Mock
    private RcaReportRepository rcaReportRepository;

    @Mock
    private InvestigationNoteRepository investigationNoteRepository;

    @Test
    @DisplayName("Should update RCA status to RESOLVED, mark humanVerified, synchronize failures, and export valid PDF")
    void shouldUpdateStatusSyncFailuresAndExportPdf() {
        PdfReportExporter realExporter = new PdfReportExporter();
        RcaService rcaService = new RcaService(
                rootCauseAnalyzer, realExporter, callRecordRepository, callEventRepository,
                webhookLogRepository, failureRecordRepository, rcaReportRepository, investigationNoteRepository);

        CallRecord call = new CallRecord();
        call.setCallId("CALL-RCA-1");
        call.setCallStatus(CallStatus.FAILED);

        RcaReport report = new RcaReport();
        report.setReportId("RCA-1001");
        report.setCallRecord(call);
        report.setProblemDescription("ASR mismatch");
        report.setAffectedComponent(ComponentType.ASR);
        report.setFailureCategory(FailureCategory.ASR_FAILURE);
        report.setSuspectedRootCause("Suspected ASR noise mismatch");
        report.setSupportingEvidence("Reference vs ASR mismatch");
        report.setConfidenceScore(new BigDecimal("90.00"));
        report.setSeverity(Severity.HIGH);
        report.setCustomerImpact("Wrong confirmation");
        report.setRecommendedAction("Tune noise suppression");
        report.setResolutionStatus(RcaStatus.ROOT_CAUSE_IDENTIFIED);
        report.setInvestigationTimestamp(LocalDateTime.of(2026, 12, 11, 10, 0, 0));

        FailureRecord failure = new FailureRecord();
        failure.setFailureId("FAIL-1");
        failure.setInvestigationStatus(RcaStatus.OPEN);

        when(rcaReportRepository.findByReportId("RCA-1001")).thenReturn(Optional.of(report));
        when(rcaReportRepository.save(any(RcaReport.class))).thenAnswer(inv -> inv.getArgument(0));
        when(failureRecordRepository.findByCallRecordCallIdOrderByDetectionTimestampAsc("CALL-RCA-1"))
                .thenReturn(List.of(failure));
        when(investigationNoteRepository.findByRcaReportReportIdOrderByCreatedAtAsc("RCA-1001"))
                .thenReturn(List.of());

        RcaStatusUpdateRequest update = new RcaStatusUpdateRequest();
        update.setResolutionStatus(RcaStatus.RESOLVED);
        update.setVerifiedRootCause("Confirmed background noise caused ASR inversion.");
        update.setVerificationResults("Re-tested with noise filter enabled.");

        RcaReportResponse updated = rcaService.updateReportStatus("RCA-1001", update);

        assertThat(updated.getResolutionStatus()).isEqualTo(RcaStatus.RESOLVED);
        assertThat(updated.isHumanVerified()).isTrue();
        assertThat(failure.getInvestigationStatus()).isEqualTo(RcaStatus.RESOLVED);
        verify(failureRecordRepository).save(failure);

        byte[] pdf = rcaService.exportReportPdf("RCA-1001");
        String header = new String(pdf, 0, 4, StandardCharsets.US_ASCII);
        assertThat(header).isEqualTo("%PDF");
    }

    @Test
    @DisplayName("Should attach investigation note to RCA report")
    void shouldAddInvestigationNote() {
        RcaService rcaService = new RcaService(
                rootCauseAnalyzer, new PdfReportExporter(), callRecordRepository, callEventRepository,
                webhookLogRepository, failureRecordRepository, rcaReportRepository, investigationNoteRepository);

        RcaReport report = new RcaReport();
        report.setReportId("RCA-1002");

        when(rcaReportRepository.findByReportId("RCA-1002")).thenReturn(Optional.of(report));
        when(investigationNoteRepository.save(any(InvestigationNote.class))).thenAnswer(inv -> inv.getArgument(0));

        InvestigationNoteRequest req = new InvestigationNoteRequest();
        req.setAuthor("analyst@voiceguard.local");
        req.setNoteContent("Checked audio SNR; confirmed noise burst at 00:02.");
        req.setVerificationNote(true);

        InvestigationNoteResponse saved = rcaService.addNote("RCA-1002", req);
        assertThat(saved.getAuthor()).isEqualTo("analyst@voiceguard.local");
        assertThat(saved.isVerificationNote()).isTrue();
    }
}
