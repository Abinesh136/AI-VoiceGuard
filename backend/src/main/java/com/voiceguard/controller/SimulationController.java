package com.voiceguard.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.voiceguard.dto.SimulateFailureRequest;
import com.voiceguard.dto.SimulationResultResponse;
import com.voiceguard.util.SampleDataGenerator;

import jakarta.validation.Valid;

/**
 * REST Controller for simulated dataset generation and failure scenario injection (ADMIN only).
 */
@RestController
@RequestMapping("/api/simulation")
public class SimulationController {

    private final SampleDataGenerator sampleDataGenerator;

    public SimulationController(SampleDataGenerator sampleDataGenerator) {
        this.sampleDataGenerator = sampleDataGenerator;
    }

    @GetMapping("/scenarios")
    public ResponseEntity<List<String>> getSupportedScenarios() {
        return ResponseEntity.ok(SampleDataGenerator.SUPPORTED_SCENARIOS);
    }

    @PostMapping("/seed")
    public ResponseEntity<SimulationResultResponse> seedSimulatedData(
            @RequestParam(defaultValue = "520") int count) {
        return ResponseEntity.status(HttpStatus.CREATED).body(sampleDataGenerator.seedSimulatedData(count));
    }

    @PostMapping("/inject-failure")
    public ResponseEntity<SimulationResultResponse> injectFailure(
            @Valid @RequestBody SimulateFailureRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(sampleDataGenerator.injectFailureScenario(request));
    }
}
