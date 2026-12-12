package com.voiceguard.controller;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import com.voiceguard.service.CallStreamService;

import jakarta.servlet.http.HttpServletResponse;

/**
 * REST Controller providing Server-Sent Events (SSE) live streaming of call events
 * across the pipeline.
 */
@RestController
@RequestMapping("/api/stream")
public class CallStreamController {

    private final CallStreamService callStreamService;

    public CallStreamController(CallStreamService callStreamService) {
        this.callStreamService = callStreamService;
    }

    @GetMapping(value = "/events", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter streamEvents(HttpServletResponse response) {
        response.setHeader("Cache-Control", "no-cache");
        response.setHeader("X-Accel-Buffering", "no");
        return callStreamService.registerClient();
    }
}
