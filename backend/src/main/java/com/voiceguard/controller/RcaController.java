package com.voiceguard.controller;

import java.util.List;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.voiceguard.dto.InvestigationNoteRequest;
import com.voiceguard.dto.InvestigationNoteResponse;
import com.voiceguard.dto.PagedResponse;
import com.voiceguard.dto.RcaReportResponse;
import com.voiceguard.dto.RcaStatusUpdateRequest;
import com.voiceguard.enums.RcaStatus;
import com.voiceguard.exception.BadRequestException;
import com.voiceguard.service.RcaService;

import jakarta.validation.Valid;

/**
 * REST Controller for Root Cause Analysis (Module 5) and RCA Report Management / PDF Export (Module 7).
 */
@RestController
@RequestMapping("/api/rca")
public class RcaController {

    private final RcaService rcaService;

    public RcaController(RcaService rcaService) {
        this.rcaService = rcaService;
    }

    @PostMapping("/analyze/{callId}")
    public ResponseEntity<RcaReportResponse> analyzeCall(@PathVariable String callId) {
        return ResponseEntity.status(HttpStatus.CREATED).body(rcaService.analyzeCall(callId));
    }

    @GetMapping("/reports")
    public ResponseEntity<PagedResponse<RcaReportResponse>> getAllReports(
            @RequestParam(required = false) RcaStatus status,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        if (page < 0 || size < 1 || size > 200) {
            throw new BadRequestException("Invalid pagination parameters: page >= 0 and 1 <= size <= 200");
        }
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "investigationTimestamp"));
        return ResponseEntity.ok(rcaService.getAllReports(status, search, pageable));
    }

    @GetMapping("/reports/{callId}")
    public ResponseEntity<List<RcaReportResponse>> getReportsByCallId(@PathVariable String callId) {
        return ResponseEntity.ok(rcaService.getReportsByCallId(callId));
    }

    @GetMapping("/reports/detail/{reportId}")
    public ResponseEntity<RcaReportResponse> getReportByReportId(@PathVariable String reportId) {
        return ResponseEntity.ok(rcaService.getReportByReportId(reportId));
    }

    @PutMapping("/reports/{reportId}/status")
    public ResponseEntity<RcaReportResponse> updateReportStatus(
            @PathVariable String reportId,
            @Valid @RequestBody RcaStatusUpdateRequest request) {
        return ResponseEntity.ok(rcaService.updateReportStatus(reportId, request));
    }

    @PostMapping("/reports/{reportId}/notes")
    public ResponseEntity<InvestigationNoteResponse> addInvestigationNote(
            @PathVariable String reportId,
            @Valid @RequestBody InvestigationNoteRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(rcaService.addNote(reportId, request));
    }

    @GetMapping(value = "/reports/{reportId}/pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> exportReportPdf(@PathVariable String reportId) {
        byte[] pdfBytes = rcaService.exportReportPdf(reportId);
        String safeFileName = "voiceguard-rca-" + reportId.replaceAll("[^a-zA-Z0-9_-]", "_") + ".pdf";

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDisposition(ContentDisposition.attachment().filename(safeFileName).build());
        headers.setContentLength(pdfBytes.length);
        return new ResponseEntity<>(pdfBytes, headers, HttpStatus.OK);
    }
}
