package com.voiceguard.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.voiceguard.analytics.AnalyticsService;
import com.voiceguard.dto.AnalyticsDtos.AgentCallStat;
import com.voiceguard.dto.AnalyticsDtos.ComponentBreakdownResponse;
import com.voiceguard.dto.AnalyticsDtos.LatencyAnalyticsResponse;
import com.voiceguard.dto.AnalyticsDtos.TrendsResponse;
import com.voiceguard.dto.AnalyticsSummaryResponse;

/**
 * REST Controller for SQL Analytics endpoints (Module 4).
 */
@RestController
@RequestMapping("/api/analytics")
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    public AnalyticsController(AnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @GetMapping("/summary")
    public ResponseEntity<AnalyticsSummaryResponse> getSummary() {
        return ResponseEntity.ok(analyticsService.getSummary());
    }

    @GetMapping("/components")
    public ResponseEntity<ComponentBreakdownResponse> getComponentBreakdown() {
        return ResponseEntity.ok(analyticsService.getComponentBreakdown());
    }

    @GetMapping("/trends")
    public ResponseEntity<TrendsResponse> getTrends() {
        return ResponseEntity.ok(analyticsService.getTrends());
    }

    @GetMapping("/agents")
    public ResponseEntity<List<AgentCallStat>> getAgentStats() {
        return ResponseEntity.ok(analyticsService.getAgentStats());
    }

    @GetMapping("/latency")
    public ResponseEntity<LatencyAnalyticsResponse> getLatencyAnalytics() {
        return ResponseEntity.ok(analyticsService.getLatencyAnalytics());
    }
}
