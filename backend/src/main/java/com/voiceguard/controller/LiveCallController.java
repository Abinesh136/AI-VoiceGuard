package com.voiceguard.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.voiceguard.dto.CallResponse;
import com.voiceguard.dto.LiveCallEndRequest;
import com.voiceguard.dto.LiveCallStartRequest;
import com.voiceguard.dto.LiveTurnResponse;
import com.voiceguard.dto.LiveUtteranceRequest;
import com.voiceguard.service.LiveCallService;

import jakarta.validation.Valid;

/**
 * REST Controller for interactive Live Call Handling, Real-Time Speech Processing,
 * Live Failure Detection, and Instant Root Cause Analysis.
 */
@RestController
@RequestMapping("/api/live-calls")
public class LiveCallController {

    private final LiveCallService liveCallService;

    public LiveCallController(LiveCallService liveCallService) {
        this.liveCallService = liveCallService;
    }

    @GetMapping("/active")
    public ResponseEntity<List<CallResponse>> getActiveCalls() {
        return ResponseEntity.ok(liveCallService.getActiveCalls());
    }

    @PostMapping("/start")
    public ResponseEntity<CallResponse> startCall(
            @Valid @RequestBody(required = false) LiveCallStartRequest request) {
        LiveCallStartRequest payload = request != null ? request : new LiveCallStartRequest();
        return ResponseEntity.status(HttpStatus.CREATED).body(liveCallService.startCall(payload));
    }

    @PostMapping("/{callId}/utterance")
    public ResponseEntity<LiveTurnResponse> processUtterance(
            @PathVariable String callId,
            @Valid @RequestBody LiveUtteranceRequest request) {
        return ResponseEntity.ok(liveCallService.processUtterance(callId, request));
    }

    @PostMapping("/{callId}/end")
    public ResponseEntity<LiveTurnResponse> endCall(
            @PathVariable String callId,
            @Valid @RequestBody(required = false) LiveCallEndRequest request) {
        return ResponseEntity.ok(liveCallService.endCall(callId, request));
    }
}
