package com.voiceguard.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.voiceguard.dto.SystemHealthResponse;
import com.voiceguard.service.SystemService;

/**
 * REST Controller exposing system health and environment verification endpoints.
 */
@RestController
@RequestMapping("/api/system")
public class SystemController {

    private final SystemService systemService;

    public SystemController(SystemService systemService) {
        this.systemService = systemService;
    }

    /**
     * Returns application health, simulation mode flag, MySQL status,
     * and configured latency thresholds.
     */
    @GetMapping("/health")
    public ResponseEntity<SystemHealthResponse> getHealth() {
        return ResponseEntity.ok(systemService.getSystemHealth());
    }
}
