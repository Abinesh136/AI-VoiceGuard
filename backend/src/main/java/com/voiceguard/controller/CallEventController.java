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

import com.voiceguard.dto.CallEventRequest;
import com.voiceguard.dto.CallEventResponse;
import com.voiceguard.service.CallEventService;

import jakarta.validation.Valid;

/**
 * REST Controller for Call Event Management (Module 2).
 */
@RestController
@RequestMapping("/api/events")
public class CallEventController {

    private final CallEventService callEventService;

    public CallEventController(CallEventService callEventService) {
        this.callEventService = callEventService;
    }

    @PostMapping
    public ResponseEntity<CallEventResponse> recordEvent(@Valid @RequestBody CallEventRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(callEventService.recordEvent(request));
    }

    @GetMapping("/call/{callId}")
    public ResponseEntity<List<CallEventResponse>> getEventsByCallId(@PathVariable String callId) {
        return ResponseEntity.ok(callEventService.getEventsByCallId(callId));
    }
}
