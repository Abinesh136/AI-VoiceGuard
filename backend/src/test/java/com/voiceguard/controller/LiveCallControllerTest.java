package com.voiceguard.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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
import com.voiceguard.dto.LiveTurnResponse;
import com.voiceguard.enums.CallStatus;
import com.voiceguard.service.LiveCallService;

@WebMvcTest(LiveCallController.class)
@Import(SecurityConfig.class)
class LiveCallControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private LiveCallService liveCallService;

    @Test
    @DisplayName("Unauthenticated requests to /api/live-calls/start should return 401")
    void shouldRejectUnauthenticatedLiveCallStart() throws Exception {
        mockMvc.perform(post("/api/live-calls/start"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "analyst", roles = "ANALYST")
    @DisplayName("Authenticated user should start, process utterance, list active, and end live call")
    void shouldHandleLiveCallEndpoints() throws Exception {
        CallResponse call = new CallResponse();
        call.setCallId("CALL-LIVE-1001");
        call.setAgentId("AGENT-FLIGHT-01");
        call.setCallStatus(CallStatus.IN_PROGRESS);
        call.setDataOriginLabel("LIVE_SESSION");

        LiveTurnResponse turn = new LiveTurnResponse();
        turn.setCall(call);
        turn.setAgentReply("Your reservation is confirmed.");
        turn.setTurnLatencyMs(720L);
        turn.setFaultProfileApplied("NONE");
        turn.setEvents(List.of());
        turn.setDetectedFailures(List.of());

        when(liveCallService.startCall(any())).thenReturn(call);
        when(liveCallService.getActiveCalls()).thenReturn(List.of(call));
        when(liveCallService.processUtterance(eq("CALL-LIVE-1001"), any())).thenReturn(turn);
        when(liveCallService.endCall(eq("CALL-LIVE-1001"), any())).thenReturn(turn);

        mockMvc.perform(post("/api/live-calls/start")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"agentId\":\"AGENT-FLIGHT-01\",\"language\":\"en-IN\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.callId").value("CALL-LIVE-1001"))
                .andExpect(jsonPath("$.callStatus").value("IN_PROGRESS"));

        mockMvc.perform(get("/api/live-calls/active"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].callId").value("CALL-LIVE-1001"));

        mockMvc.perform(post("/api/live-calls/CALL-LIVE-1001/utterance")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"spokenText\":\"Check my reservation\",\"faultProfile\":\"NONE\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.agentReply").value("Your reservation is confirmed."));

        mockMvc.perform(post("/api/live-calls/CALL-LIVE-1001/end")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"dropped\":false,\"triggerWebhook\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.call.callId").value("CALL-LIVE-1001"));
    }
}
