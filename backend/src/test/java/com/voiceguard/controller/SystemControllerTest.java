package com.voiceguard.controller;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import com.voiceguard.config.SecurityConfig;
import com.voiceguard.dto.SystemHealthResponse;
import com.voiceguard.service.SystemService;

@WebMvcTest(SystemController.class)
@Import(SecurityConfig.class)
class SystemControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private SystemService systemService;

    @Test
    @DisplayName("GET /api/system/health should return 200 OK with health payload")
    void shouldReturnSystemHealth() throws Exception {
        SystemHealthResponse mockResponse = new SystemHealthResponse(
                "VoiceGuard",
                "1.0.0-SNAPSHOT",
                "UP",
                true,
                "UP",
                Map.of("highLatencyMs", 1500L),
                Instant.parse("2026-12-11T15:00:00Z")
        );

        when(systemService.getSystemHealth()).thenReturn(mockResponse);

        mockMvc.perform(get("/api/system/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.applicationName").value("VoiceGuard"))
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.databaseStatus").value("UP"))
                .andExpect(jsonPath("$.simulationMode").value(true))
                .andExpect(jsonPath("$.configuredThresholdsMs.highLatencyMs").value(1500));
    }
}
