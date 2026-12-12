package com.voiceguard.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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
import com.voiceguard.dto.CallEventResponse;
import com.voiceguard.enums.ComponentType;
import com.voiceguard.enums.EventStatus;
import com.voiceguard.service.CallEventService;

@WebMvcTest(CallEventController.class)
@Import(SecurityConfig.class)
@WithMockUser(username = "analyst", roles = "ANALYST")
class CallEventControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private CallEventService callEventService;

    @Test
    @DisplayName("POST /api/events should return 201 Created")
    void shouldCreateEvent() throws Exception {
        CallEventResponse response = new CallEventResponse();
        response.setEventId("EVT-001");
        response.setCallId("CALL-1001");
        response.setComponent(ComponentType.ASR);
        response.setEventStatus(EventStatus.ERROR);

        when(callEventService.recordEvent(any())).thenReturn(response);

        String body = """
                {
                  "callId": "CALL-1001",
                  "component": "ASR",
                  "eventType": "TRANSCRIPTION_FAILED",
                  "eventStatus": "ERROR",
                  "latencyMs": 950,
                  "errorCode": "ASR_503",
                  "errorMessage": "Speech recognition timeout",
                  "eventTimestamp": "2026-12-11T10:00:05"
                }
                """;

        mockMvc.perform(post("/api/events")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.eventId").value("EVT-001"))
                .andExpect(jsonPath("$.component").value("ASR"));
    }

    @Test
    @DisplayName("GET /api/events/call/{callId} should return list of events")
    void shouldGetEventsForCall() throws Exception {
        CallEventResponse e1 = new CallEventResponse();
        e1.setEventId("EVT-001");
        e1.setCallId("CALL-1001");
        e1.setComponent(ComponentType.TELEPHONY);
        e1.setEventStatus(EventStatus.SUCCESS);
        e1.setEventTimestamp(LocalDateTime.of(2026, 12, 11, 10, 0, 1));

        when(callEventService.getEventsByCallId("CALL-1001")).thenReturn(List.of(e1));

        mockMvc.perform(get("/api/events/call/CALL-1001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].eventId").value("EVT-001"))
                .andExpect(jsonPath("$[0].component").value("TELEPHONY"));
    }
}
