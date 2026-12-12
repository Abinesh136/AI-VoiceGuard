package com.voiceguard.service;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.voiceguard.dto.InvestigationNoteRequest;
import com.voiceguard.dto.InvestigationNoteResponse;
import com.voiceguard.dto.PagedResponse;
import com.voiceguard.dto.RcaReportResponse;
import com.voiceguard.dto.RcaStatusUpdateRequest;
import com.voiceguard.entity.CallEvent;
import com.voiceguard.entity.CallRecord;
import com.voiceguard.entity.InvestigationNote;
import com.voiceguard.entity.RcaReport;
import com.voiceguard.entity.WebhookLog;
import com.voiceguard.enums.RcaStatus;
import com.voiceguard.exception.ResourceNotFoundException;
import com.voiceguard.rca.RootCauseAnalyzer;
import com.voiceguard.report.PdfReportExporter;
import com.voiceguard.repository.CallEventRepository;
import com.voiceguard.repository.CallRecordRepository;
import com.voiceguard.repository.FailureRecordRepository;
import com.voiceguard.repository.InvestigationNoteRepository;
import com.voiceguard.repository.RcaReportRepository;
import com.voiceguard.repository.WebhookLogRepository;
import com.voiceguard.util.DtoMapper;

/**
 * Service coordinating evidence-based RCA generation, report lookup,
 * status/verification updates, investigation notes, and PDF export (Modules 5 & 7).
 */
@Service
public class RcaService {

    private static final Logger log = LoggerFactory.getLogger(RcaService.class);

    private final RootCauseAnalyzer rootCauseAnalyzer;
    private final PdfReportExporter pdfReportExporter;
    private final CallRecordRepository callRecordRepository;
    private final CallEventRepository callEventRepository;
    private final WebhookLogRepository webhookLogRepository;
    private final FailureRecordRepository failureRecordRepository;
    private final RcaReportRepository rcaReportRepository;
    private final InvestigationNoteRepository investigationNoteRepository;

    public RcaService(
            RootCauseAnalyzer rootCauseAnalyzer,
            PdfReportExporter pdfReportExporter,
            CallRecordRepository callRecordRepository,
            CallEventRepository callEventRepository,
            WebhookLogRepository webhookLogRepository,
            FailureRecordRepository failureRecordRepository,
            RcaReportRepository rcaReportRepository,
            InvestigationNoteRepository investigationNoteRepository) {
        this.rootCauseAnalyzer = rootCauseAnalyzer;
        this.pdfReportExporter = pdfReportExporter;
        this.callRecordRepository = callRecordRepository;
        this.callEventRepository = callEventRepository;
        this.webhookLogRepository = webhookLogRepository;
        this.failureRecordRepository = failureRecordRepository;
        this.rcaReportRepository = rcaReportRepository;
        this.investigationNoteRepository = investigationNoteRepository;
    }

    @Transactional
    public RcaReportResponse analyzeCall(String callId) {
        CallRecord call = callRecordRepository.findByCallId(callId)
                .orElseThrow(() -> new ResourceNotFoundException("Call not found with callId: " + callId));

        List<CallEvent> events = callEventRepository.findByCallRecordCallIdOrderByEventTimestampAsc(callId);
        List<WebhookLog> webhooks = webhookLogRepository.findByCallRecordCallIdOrderByRequestTimestampAsc(callId);

        RcaReport generated = rootCauseAnalyzer.analyze(call, events, webhooks);
        RcaReport saved = rcaReportRepository.save(generated);
        log.info("Generated RCA report {} for call {} -> suspected={} ({}%)",
                saved.getReportId(), callId, saved.getFailureCategory(), saved.getConfidenceScore());

        return DtoMapper.toRcaReportResponse(saved, List.of());
    }

    @Transactional(readOnly = true)
    public PagedResponse<RcaReportResponse> getAllReports(RcaStatus status, Pageable pageable) {
        return getAllReports(status, null, pageable);
    }

    @Transactional(readOnly = true)
    public PagedResponse<RcaReportResponse> getAllReports(RcaStatus status, String search, Pageable pageable) {
        String normalizedSearch = (search != null && !search.isBlank()) ? search.trim() : null;
        Page<RcaReport> page = (normalizedSearch != null)
                ? rcaReportRepository.searchReports(status, normalizedSearch, pageable)
                : (status != null
                        ? rcaReportRepository.findByResolutionStatus(status, pageable)
                        : rcaReportRepository.findAll(pageable));

        Page<RcaReportResponse> mapped = page.map(report -> {
            List<InvestigationNote> notes = investigationNoteRepository
                    .findByRcaReportReportIdOrderByCreatedAtAsc(report.getReportId());
            return DtoMapper.toRcaReportResponse(report, notes);
        });
        return PagedResponse.from(mapped);
    }

    @Transactional(readOnly = true)
    public List<RcaReportResponse> getReportsByCallId(String callId) {
        if (!callRecordRepository.existsByCallId(callId)) {
            throw new ResourceNotFoundException("Call not found with callId: " + callId);
        }
        return rcaReportRepository.findByCallRecordCallIdOrderByInvestigationTimestampDesc(callId)
                .stream()
                .map(report -> DtoMapper.toRcaReportResponse(
                        report,
                        investigationNoteRepository.findByRcaReportReportIdOrderByCreatedAtAsc(report.getReportId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public RcaReportResponse getReportByReportId(String reportId) {
        RcaReport report = findReportOrThrow(reportId);
        List<InvestigationNote> notes = investigationNoteRepository
                .findByRcaReportReportIdOrderByCreatedAtAsc(report.getReportId());
        return DtoMapper.toRcaReportResponse(report, notes);
    }

    @Transactional
    public RcaReportResponse updateReportStatus(String reportId, RcaStatusUpdateRequest request) {
        RcaReport report = findReportOrThrow(reportId);
        report.setResolutionStatus(request.getResolutionStatus());

        if (request.getVerifiedRootCause() != null && !request.getVerifiedRootCause().isBlank()) {
            report.setVerifiedRootCause(request.getVerifiedRootCause().trim());
        }
        if (request.getVerificationResults() != null && !request.getVerificationResults().isBlank()) {
            report.setVerificationResults(request.getVerificationResults().trim());
        }
        if (request.getHumanVerified() != null) {
            report.setHumanVerified(request.getHumanVerified());
        } else if (request.getResolutionStatus() == RcaStatus.RESOLVED
                || (request.getVerifiedRootCause() != null && !request.getVerifiedRootCause().isBlank())) {
            report.setHumanVerified(true);
        }

        RcaReport saved = rcaReportRepository.save(report);

        // Synchronize investigation status on associated FailureRecord entries
        failureRecordRepository.findByCallRecordCallIdOrderByDetectionTimestampAsc(
                saved.getCallRecord().getCallId()).forEach(failure -> {
            failure.setInvestigationStatus(saved.getResolutionStatus());
            failureRecordRepository.save(failure);
        });

        List<InvestigationNote> notes = investigationNoteRepository
                .findByRcaReportReportIdOrderByCreatedAtAsc(saved.getReportId());
        log.info("Updated RCA report {} status to {} (humanVerified={})",
                reportId, saved.getResolutionStatus(), saved.isHumanVerified());
        return DtoMapper.toRcaReportResponse(saved, notes);
    }

    @Transactional
    public InvestigationNoteResponse addNote(String reportId, InvestigationNoteRequest request) {
        RcaReport report = findReportOrThrow(reportId);

        InvestigationNote note = new InvestigationNote();
        note.setRcaReport(report);
        note.setAuthor(request.getAuthor().trim());
        note.setNoteContent(request.getNoteContent().trim());
        note.setVerificationNote(request.isVerificationNote());

        InvestigationNote saved = investigationNoteRepository.save(note);
        return DtoMapper.toNoteResponse(saved);
    }

    @Transactional(readOnly = true)
    public byte[] exportReportPdf(String reportId) {
        RcaReport report = findReportOrThrow(reportId);
        List<InvestigationNote> notes = investigationNoteRepository
                .findByRcaReportReportIdOrderByCreatedAtAsc(report.getReportId());
        return pdfReportExporter.exportToPdf(report, notes);
    }

    private RcaReport findReportOrThrow(String reportId) {
        return rcaReportRepository.findByReportId(reportId)
                .orElseThrow(() -> new ResourceNotFoundException("RCA report not found with reportId: " + reportId));
    }
}
