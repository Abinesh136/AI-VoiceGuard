package com.voiceguard.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

import com.voiceguard.dto.CallRequest;
import com.voiceguard.dto.CallResponse;
import com.voiceguard.dto.ImportResultResponse;
import com.voiceguard.entity.CallRecord;
import com.voiceguard.enums.CallStatus;
import com.voiceguard.exception.DuplicateResourceException;
import com.voiceguard.exception.ResourceNotFoundException;
import com.voiceguard.repository.CallRecordRepository;

@ExtendWith(MockitoExtension.class)
class CallServiceTest {

    @Mock
    private CallRecordRepository callRecordRepository;

    private CallService callService;

    @BeforeEach
    void setUp() {
        callService = new CallService(callRecordRepository);
    }

    @Test
    @DisplayName("Should register a new simulated call")
    void shouldRegisterNewCall() {
        CallRequest request = buildSampleRequest("CALL-1001", CallStatus.SUCCESS);
        when(callRecordRepository.existsByCallId("CALL-1001")).thenReturn(false);
        when(callRecordRepository.save(any(CallRecord.class))).thenAnswer(inv -> {
            CallRecord saved = inv.getArgument(0);
            saved.setId(1L);
            return saved;
        });

        CallResponse response = callService.registerCall(request);

        assertThat(response.getCallId()).isEqualTo("CALL-1001");
        assertThat(response.getCallStatus()).isEqualTo(CallStatus.SUCCESS);
        assertThat(response.getDataOriginLabel()).isEqualTo("SIMULATED_DATA");
        verify(callRecordRepository).save(any(CallRecord.class));
    }

    @Test
    @DisplayName("Should throw DuplicateResourceException when callId already exists")
    void shouldRejectDuplicateCallId() {
        CallRequest request = buildSampleRequest("CALL-1001", CallStatus.SUCCESS);
        when(callRecordRepository.existsByCallId("CALL-1001")).thenReturn(true);

        assertThatThrownBy(() -> callService.registerCall(request))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("CALL-1001");
    }

    @Test
    @DisplayName("Should throw ResourceNotFoundException when callId is not found")
    void shouldThrowWhenCallNotFound() {
        when(callRecordRepository.findByCallId("MISSING-99")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> callService.getCallByCallId("MISSING-99"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("MISSING-99");
    }

    @Test
    @DisplayName("Should import valid rows from CSV and skip duplicates")
    void shouldImportCallsFromCsv() {
        String csv = """
                callId,agentId,customerRef,callStatus,language,durationSeconds,totalLatencyMs,callCost,callStartTime
                CALL-CSV-1,AGENT-1,CUST-1,SUCCESS,en-IN,60,700,0.0500,2026-12-10T10:00:00
                CALL-CSV-2,AGENT-1,CUST-2,FAILED,en-IN,30,1800,0.0300,2026-12-10T10:05:00
                """;
        MockMultipartFile file = new MockMultipartFile(
                "file", "calls.csv", "text/csv", csv.getBytes(StandardCharsets.UTF_8));

        when(callRecordRepository.existsByCallId("CALL-CSV-1")).thenReturn(false);
        when(callRecordRepository.existsByCallId("CALL-CSV-2")).thenReturn(true);
        when(callRecordRepository.save(any(CallRecord.class))).thenAnswer(inv -> inv.getArgument(0));

        ImportResultResponse result = callService.importCallsFromCsv(file);

        assertThat(result.getTotalReceived()).isEqualTo(2);
        assertThat(result.getImportedCount()).isEqualTo(1);
        assertThat(result.getSkippedCount()).isEqualTo(1);
        assertThat(result.getDataOriginLabel()).isEqualTo("SIMULATED_DATA");
        assertThat(result.getErrors()).hasSize(1);
    }

    @Test
    @DisplayName("Should import calls from JSON list")
    void shouldImportCallsFromJson() {
        CallRequest r1 = buildSampleRequest("CALL-JSON-1", CallStatus.SUCCESS);
        when(callRecordRepository.existsByCallId("CALL-JSON-1")).thenReturn(false);
        when(callRecordRepository.save(any(CallRecord.class))).thenAnswer(inv -> inv.getArgument(0));

        ImportResultResponse result = callService.importCallsFromJson(List.of(r1));

        assertThat(result.getImportedCount()).isEqualTo(1);
        assertThat(result.getSkippedCount()).isZero();
    }

    private CallRequest buildSampleRequest(String callId, CallStatus status) {
        CallRequest req = new CallRequest();
        req.setCallId(callId);
        req.setAgentId("AGENT-FLIGHT-01");
        req.setCustomerRef("CUST-SYN-001");
        req.setCallStatus(status);
        req.setLanguage("en-IN");
        req.setDurationSeconds(45);
        req.setTotalLatencyMs(820L);
        req.setCallCost(new BigDecimal("0.0450"));
        req.setCallStartTime(LocalDateTime.of(2026, 12, 11, 10, 0, 0));
        return req;
    }
}
