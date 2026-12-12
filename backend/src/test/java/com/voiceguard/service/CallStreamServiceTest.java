package com.voiceguard.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import java.io.IOException;
import java.lang.reflect.Field;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import com.voiceguard.dto.CallEventResponse;
import com.voiceguard.enums.ComponentType;
import com.voiceguard.enums.EventStatus;

class CallStreamServiceTest {

    @Test
    @DisplayName("Should register client and broadcast event successfully")
    void shouldRegisterAndBroadcastEvent() {
        CallStreamService streamService = new CallStreamService();

        SseEmitter emitter = streamService.registerClient();
        assertThat(emitter).isNotNull();
        assertThat(streamService.getActiveClientCount()).isEqualTo(1);

        CallEventResponse event = buildSampleEvent("EVT-TEST-1", "CALL-TEST-1");

        // Broadcasting event should execute without throwing errors
        streamService.broadcastEvent(event);
        assertThat(streamService.getActiveClientCount()).isEqualTo(1);

        // Null event should safely be ignored
        streamService.broadcastEvent(null);
    }

    @Test
    @DisplayName("Should isolate failed emitter and still broadcast to remaining active clients")
    @SuppressWarnings("unchecked")
    void shouldContinueBroadcastingWhenOneClientFails() throws Exception {
        CallStreamService streamService = new CallStreamService();

        SseEmitter deadEmitter = mock(SseEmitter.class);
        SseEmitter healthyEmitter = mock(SseEmitter.class);
        doThrow(new IOException("Broken pipe")).when(deadEmitter).send(any(SseEmitter.SseEventBuilder.class));

        Field emittersField = CallStreamService.class.getDeclaredField("emitters");
        emittersField.setAccessible(true);
        List<SseEmitter> emitters = (List<SseEmitter>) emittersField.get(streamService);
        emitters.add(deadEmitter);
        emitters.add(healthyEmitter);

        CallEventResponse event = buildSampleEvent("EVT-TEST-2", "CALL-TEST-2");
        streamService.broadcastEvent(event);

        // Dead emitter should be removed without throwing, and healthy emitter must still receive the event
        assertThat(streamService.getActiveClientCount()).isEqualTo(1);
        verify(healthyEmitter).send(any(SseEmitter.SseEventBuilder.class));
    }

    private CallEventResponse buildSampleEvent(String eventId, String callId) {
        CallEventResponse event = new CallEventResponse();
        event.setEventId(eventId);
        event.setCallId(callId);
        event.setComponent(ComponentType.ASR);
        event.setEventType("ASR_START");
        event.setEventStatus(EventStatus.SUCCESS);
        event.setLatencyMs(150L);
        event.setEventTimestamp(LocalDateTime.now());
        return event;
    }
}
