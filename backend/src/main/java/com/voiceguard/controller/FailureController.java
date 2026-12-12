package com.voiceguard.controller;

import java.util.List;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.voiceguard.dto.FailureResponse;
import com.voiceguard.dto.PagedResponse;
import com.voiceguard.enums.ComponentType;
import com.voiceguard.enums.FailureCategory;
import com.voiceguard.enums.RcaStatus;
import com.voiceguard.service.FailureService;

/**
 * REST Controller for Failure Detection Engine endpoints (Module 3).
 */
@RestController
@RequestMapping("/api/failures")
public class FailureController {

    private final FailureService failureService;

    public FailureController(FailureService failureService) {
        this.failureService = failureService;
    }

    @PostMapping("/detect/{callId}")
    public ResponseEntity<List<FailureResponse>> detectFailures(@PathVariable String callId) {
        return ResponseEntity.ok(failureService.detectFailuresForCall(callId));
    }

    @GetMapping
    public ResponseEntity<PagedResponse<FailureResponse>> getFailures(
            @RequestParam(required = false) FailureCategory category,
            @RequestParam(required = false) RcaStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "detectionTimestamp"));
        return ResponseEntity.ok(failureService.getFailures(category, status, pageable));
    }

    @GetMapping("/component/{component}")
    public ResponseEntity<PagedResponse<FailureResponse>> getFailuresByComponent(
            @PathVariable ComponentType component,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "detectionTimestamp"));
        return ResponseEntity.ok(failureService.getFailuresByComponent(component, pageable));
    }

    @GetMapping("/{id}")
    public ResponseEntity<FailureResponse> getFailureById(@PathVariable String id) {
        return ResponseEntity.ok(failureService.getFailureById(id));
    }
}
