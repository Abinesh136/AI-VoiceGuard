package com.voiceguard.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import com.voiceguard.config.SecurityConfig;
import com.voiceguard.dto.SimulationResultResponse;
import com.voiceguard.util.SampleDataGenerator;

@WebMvcTest(SimulationController.class)
@Import(SecurityConfig.class)
class SimulationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private SampleDataGenerator sampleDataGenerator;

    @Test
    @DisplayName("Unauthenticated requests to /api/simulation/** should return 401 Unauthorized")
    void shouldRejectUnauthenticatedUser() throws Exception {
        mockMvc.perform(get("/api/simulation/scenarios"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "analyst", roles = "ANALYST")
    @DisplayName("ANALYST role should receive 403 Forbidden on ADMIN-only /api/simulation/**")
    void shouldForbidAnalystOnSimulationEndpoints() throws Exception {
        mockMvc.perform(post("/api/simulation/seed"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    @DisplayName("ADMIN role should be allowed to seed simulated calls and inject failure scenarios")
    void shouldAllowAdminToSeedAndInject() throws Exception {
        SimulationResultResponse result = new SimulationResultResponse();
        result.setScenario("ASR_MISMATCH");
        result.setCallsGenerated(1);
        result.setFailuresDetected(1);

        when(sampleDataGenerator.injectFailureScenario(any())).thenReturn(result);

        mockMvc.perform(post("/api/simulation/inject-failure")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "scenario": "ASR_MISMATCH",
                                  "agentId": "AGENT-FLIGHT-01",
                                  "language": "en-IN",
                                  "autoRunDetection": true,
                                  "autoGenerateRca": true
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.scenario").value("ASR_MISMATCH"))
                .andExpect(jsonPath("$.dataOriginLabel").value("SIMULATED_DATA"))
                .andExpect(jsonPath("$.callsGenerated").value(1));
    }
}
