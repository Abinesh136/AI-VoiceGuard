package com.voiceguard.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.voiceguard.dto.CallEventRequest;
import com.voiceguard.dto.CallEventResponse;
import com.voiceguard.entity.CallEvent;
import com.voiceguard.entity.CallRecord;
import com.voiceguard.enums.ComponentType;
import com.voiceguard.enums.EventStatus;
import com.voiceguard.exception.ResourceNotFoundException;
import com.voiceguard.repository.CallEventRepository;
import com.voiceguard.repository.CallRecordRepository;

@ExtendWith(MockitoExtension.class)
class CallEventServiceTest {

    @Mock
    private CallEventRepository callEventRepository;

    @Mock
    private CallRecordRepository callRecordRepository;

    @Mock
    private CallStreamService callStreamService;

    private CallEventService callEventService;

    @BeforeEach
    void setUp() {
        callEventService = new CallEventService(callEventRepository, callRecordRepository, callStreamService);
    }

    @Test
    @DisplayName("Should record pipeline event for an existing call")
    void shouldRecordEvent() {
        CallRecord call = new CallRecord();
        call.setCallId("CALL-1001");

        CallEventRequest req = new CallEventRequest();
        req.setCallId("CALL-1001");
        req.setComponent(ComponentType.ASR);
        req.setEventType("TRANSCRIPTION_COMPLETED");
        req.setEventStatus(EventStatus.SUCCESS);
        req.setLatencyMs(420L);
        req.setEventTimestamp(LocalDateTime.of(2026, 12, 11, 10, 0, 2));

        when(callRecordRepository.findByCallId("CALL-1001")).thenReturn(Optional.of(call));
        when(callEventRepository.save(any(CallEvent.class))).thenAnswer(inv -> {
            CallEvent saved = inv.getArgument(0);
            saved.setId(10L);
            return saved;
        });

        CallEventResponse response = callEventService.recordEvent(req);

        assertThat(response.getCallId()).isEqualTo("CALL-1001");
        assertThat(response.getComponent()).isEqualTo(ComponentType.ASR);
        assertThat(response.getEventId()).startsWith("EVT-");
        verify(callStreamService).broadcastEvent(response);
    }

    @Test
    @DisplayName("Should throw ResourceNotFoundException when recording event for unknown call")
    void shouldFailWhenCallMissing() {
        CallEventRequest req = new CallEventRequest();
        req.setCallId("UNKNOWN-1");
        req.setComponent(ComponentType.LLM);
        req.setEventType("LLM_RESPONSE");
        req.setEventStatus(EventStatus.ERROR);
        req.setLatencyMs(900L);
        req.setEventTimestamp(LocalDateTime.now());

        when(callRecordRepository.findByCallId("UNKNOWN-1")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> callEventService.recordEvent(req))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("Should return chronological events for existing call")
    void shouldReturnChronologicalEvents() {
        CallRecord call = new CallRecord();
        call.setCallId("CALL-1001");

        CallEvent e1 = new CallEvent();
        e1.setEventId("EVT-1");
        e1.setCallRecord(call);
        e1.setComponent(ComponentType.ASR);
        e1.setEventType("ASR_DONE");
        e1.setEventStatus(EventStatus.SUCCESS);
        e1.setLatencyMs(300L);
        e1.setEventTimestamp(LocalDateTime.of(2026, 12, 11, 10, 0, 1));

        when(callRecordRepository.existsByCallId("CALL-1001")).thenReturn(true);
        when(callEventRepository.findByCallRecordCallIdOrderByEventTimestampAsc("CALL-1001"))
                .thenReturn(List.of(e1));

        List<CallEventResponse> events = callEventService.getEventsByCallId("CALL-1001");

        assertThat(events).hasSize(1);
        assertThat(events.get(0).getEventId()).isEqualTo("EVT-1");
    }
}
