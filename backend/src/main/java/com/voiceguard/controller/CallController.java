package com.voiceguard.controller;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.voiceguard.dto.CallRequest;
import com.voiceguard.dto.CallResponse;
import com.voiceguard.dto.ImportResultResponse;
import com.voiceguard.dto.PagedResponse;
import com.voiceguard.enums.CallStatus;
import com.voiceguard.exception.BadRequestException;
import com.voiceguard.service.CallService;

import jakarta.validation.Valid;

/**
 * REST Controller for Call Data Management (Module 1).
 */
@Validated
@RestController
@RequestMapping("/api/calls")
public class CallController {

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "callStartTime", "callId", "agentId", "callStatus",
            "durationSeconds", "totalLatencyMs", "callCost", "createdAt");

    private final CallService callService;

    public CallController(CallService callService) {
        this.callService = callService;
    }

    @PostMapping
    public ResponseEntity<CallResponse> registerCall(@Valid @RequestBody CallRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(callService.registerCall(request));
    }

    @GetMapping
    public ResponseEntity<PagedResponse<CallResponse>> getAllCalls(
            @RequestParam(required = false) CallStatus status,
            @RequestParam(required = false) String agentId,
            @RequestParam(required = false) String language,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "callStartTime") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir) {

        Pageable pageable = buildPageable(page, size, sortBy, sortDir);
        return ResponseEntity.ok(callService.getCalls(
                status, agentId, language, startDate, endDate, search, pageable));
    }

    @GetMapping("/failed")
    public ResponseEntity<PagedResponse<CallResponse>> getFailedCalls(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "callStartTime") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir) {

        Pageable pageable = buildPageable(page, size, sortBy, sortDir);
        return ResponseEntity.ok(callService.getFailedCalls(pageable));
    }

    @GetMapping("/status/{status}")
    public ResponseEntity<PagedResponse<CallResponse>> getCallsByStatus(
            @PathVariable CallStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "callStartTime") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir) {

        Pageable pageable = buildPageable(page, size, sortBy, sortDir);
        return ResponseEntity.ok(callService.getCallsByStatus(status, pageable));
    }

    @GetMapping("/{callId}")
    public ResponseEntity<CallResponse> getCallById(@PathVariable String callId) {
        return ResponseEntity.ok(callService.getCallByCallId(callId));
    }

    @PutMapping("/{callId}")
    public ResponseEntity<CallResponse> updateCall(
            @PathVariable String callId,
            @Valid @RequestBody CallRequest request) {
        return ResponseEntity.ok(callService.updateCall(callId, request));
    }

    @PostMapping("/import/json")
    public ResponseEntity<ImportResultResponse> importCallsFromJson(
            @Valid @RequestBody List<@Valid CallRequest> requests) {
        return ResponseEntity.status(HttpStatus.CREATED).body(callService.importCallsFromJson(requests));
    }

    @PostMapping(value = "/import/csv", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ImportResultResponse> importCallsFromCsv(
            @RequestParam("file") MultipartFile file) {
        return ResponseEntity.status(HttpStatus.CREATED).body(callService.importCallsFromCsv(file));
    }

    private Pageable buildPageable(int page, int size, String sortBy, String sortDir) {
        if (page < 0 || size < 1 || size > 200) {
            throw new BadRequestException("Invalid pagination parameters: page >= 0 and 1 <= size <= 200");
        }
        String validatedSort = ALLOWED_SORT_FIELDS.contains(sortBy) ? sortBy : "callStartTime";
        Sort.Direction direction = "asc".equalsIgnoreCase(sortDir) ? Sort.Direction.ASC : Sort.Direction.DESC;
        return PageRequest.of(page, size, Sort.by(direction, validatedSort));
    }
}
