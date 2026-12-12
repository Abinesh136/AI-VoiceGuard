package com.voiceguard.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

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
import com.voiceguard.dto.CallResponse;
import com.voiceguard.dto.PagedResponse;
import com.voiceguard.enums.CallStatus;
import com.voiceguard.exception.ResourceNotFoundException;
import com.voiceguard.service.CallService;

@WebMvcTest(CallController.class)
@Import(SecurityConfig.class)
@WithMockUser(username = "analyst", roles = "ANALYST")
class CallControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private CallService callService;

    @Test
    @DisplayName("POST /api/calls should return 201 Created for valid payload")
    void shouldCreateCall() throws Exception {
        CallResponse response = new CallResponse();
        response.setCallId("CALL-1001");
        response.setAgentId("AGENT-01");
        response.setCallStatus(CallStatus.SUCCESS);
        response.setDataOriginLabel("SIMULATED_DATA");

        when(callService.registerCall(any())).thenReturn(response);

        String body = """
                {
                  "callId": "CALL-1001",
                  "agentId": "AGENT-01",
                  "customerRef": "CUST-SYN-100",
                  "callStatus": "SUCCESS",
                  "language": "en-IN",
                  "durationSeconds": 60,
                  "totalLatencyMs": 750,
                  "callCost": 0.0550,
                  "callStartTime": "2026-12-11T10:00:00"
                }
                """;

        mockMvc.perform(post("/api/calls")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.callId").value("CALL-1001"))
                .andExpect(jsonPath("$.callStatus").value("SUCCESS"));
    }

    @Test
    @DisplayName("POST /api/calls should return 400 Bad Request with field validation errors when required fields are missing")
    void shouldReturn400WhenValidationFails() throws Exception {
        String invalidBody = """
                {
                  "callId": "",
                  "totalLatencyMs": -10
                }
                """;

        mockMvc.perform(post("/api/calls")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.validationErrors.callId").exists())
                .andExpect(jsonPath("$.validationErrors.totalLatencyMs").exists());
    }

    @Test
    @DisplayName("GET /api/calls/{callId} should return 404 Not Found via GlobalExceptionHandler when missing")
    void shouldReturn404WhenCallNotFound() throws Exception {
        when(callService.getCallByCallId("CALL-999"))
                .thenThrow(new ResourceNotFoundException("Call not found with callId: CALL-999"));

        mockMvc.perform(get("/api/calls/CALL-999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Call not found with callId: CALL-999"));
    }

    @Test
    @DisplayName("GET /api/calls/failed should return paginated failed calls")
    void shouldReturnFailedCalls() throws Exception {
        CallResponse failedCall = new CallResponse();
        failedCall.setCallId("CALL-ERR-1");
        failedCall.setCallStatus(CallStatus.FAILED);
        failedCall.setCallCost(new BigDecimal("0.0200"));
        failedCall.setCallStartTime(LocalDateTime.of(2026, 12, 11, 10, 0, 0));

        PagedResponse<CallResponse> paged = new PagedResponse<>(List.of(failedCall), 0, 20, 1, 1, true);
        when(callService.getFailedCalls(any())).thenReturn(paged);

        mockMvc.perform(get("/api/calls/failed"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].callId").value("CALL-ERR-1"));
    }
}
