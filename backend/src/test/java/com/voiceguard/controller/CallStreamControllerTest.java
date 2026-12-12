package com.voiceguard.controller;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import com.voiceguard.config.SecurityConfig;
import com.voiceguard.service.CallStreamService;

@WebMvcTest(CallStreamController.class)
@Import(SecurityConfig.class)
class CallStreamControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private CallStreamService callStreamService;

    @Test
    @DisplayName("GET /api/stream/events should connect and return text/event-stream")
    void shouldConnectToStream() throws Exception {
        when(callStreamService.registerClient()).thenReturn(new SseEmitter());

        mockMvc.perform(get("/api/stream/events").accept(MediaType.TEXT_EVENT_STREAM))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Accel-Buffering", "no"));
    }
}
