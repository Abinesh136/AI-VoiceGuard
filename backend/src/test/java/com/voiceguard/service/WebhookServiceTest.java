package com.voiceguard.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.voiceguard.dto.WebhookRequest;
import com.voiceguard.dto.WebhookResponse;
import com.voiceguard.dto.WebhookSummaryResponse;
import com.voiceguard.entity.CallRecord;
import com.voiceguard.entity.WebhookLog;
import com.voiceguard.enums.WebhookDeliveryStatus;
import com.voiceguard.exception.BadRequestException;
import com.voiceguard.repository.CallRecordRepository;
import com.voiceguard.repository.WebhookLogRepository;

@ExtendWith(MockitoExtension.class)
class WebhookServiceTest {

    @Mock
    private WebhookLogRepository webhookLogRepository;

    @Mock
    private CallRecordRepository callRecordRepository;

    @InjectMocks
    private WebhookService webhookService;

    @Test
    @DisplayName("Should record webhook and classify HTTP 500 error")
    void shouldRecordAndClassifyWebhook() {
        CallRecord call = new CallRecord();
        call.setCallId("CALL-1001");

        WebhookRequest request = new WebhookRequest();
        request.setWebhookId("WH-1001");
        request.setCallId("CALL-1001");
        request.setDestinationEndpoint("https://sim-crm.voiceguard.local/hook");
        request.setHttpMethod("POST");
        request.setIdempotencyKey("idem-1001");
        request.setHttpStatusCode(500);
        request.setDeliveryStatus(WebhookDeliveryStatus.FAILED);
        request.setRetryCount(2);
        request.setRequestTimestamp(LocalDateTime.of(2026, 12, 11, 10, 0, 0));

        when(callRecordRepository.findByCallId("CALL-1001")).thenReturn(Optional.of(call));
        when(webhookLogRepository.existsByWebhookId("WH-1001")).thenReturn(false);
        when(webhookLogRepository.save(any(WebhookLog.class))).thenAnswer(inv -> inv.getArgument(0));

        WebhookResponse response = webhookService.recordWebhook(request);

        assertThat(response.getFailureClassification()).isEqualTo("HTTP_500_SERVER_ERROR");
        assertThat(response.isIdempotentSafeToRetry()).isTrue();
    }

    @Test
    @DisplayName("Should block unsafe POST webhook retry when idempotencyKey is missing")
    void shouldBlockUnsafeRetryWithoutIdempotencyKey() {
        CallRecord call = new CallRecord();
        call.setCallId("CALL-1002");

        WebhookLog unsafeWebhook = new WebhookLog();
        unsafeWebhook.setWebhookId("WH-UNSAFE");
        unsafeWebhook.setCallRecord(call);
        unsafeWebhook.setHttpMethod("POST");
        unsafeWebhook.setIdempotencyKey(null);
        unsafeWebhook.setDeliveryStatus(WebhookDeliveryStatus.FAILED);

        when(webhookLogRepository.findByWebhookId("WH-UNSAFE")).thenReturn(Optional.of(unsafeWebhook));

        assertThatThrownBy(() -> webhookService.retryWebhook("WH-UNSAFE", true))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Unsafe retry blocked");
    }

    @Test
    @DisplayName("Should allow idempotent POST webhook retry and mark SUCCESS")
    void shouldRetryIdempotentWebhook() {
        CallRecord call = new CallRecord();
        call.setCallId("CALL-1003");

        WebhookLog safeWebhook = new WebhookLog();
        safeWebhook.setWebhookId("WH-SAFE");
        safeWebhook.setCallRecord(call);
        safeWebhook.setDestinationEndpoint("https://sim-crm.voiceguard.local/hook");
        safeWebhook.setHttpMethod("POST");
        safeWebhook.setIdempotencyKey("idem-key-123");
        safeWebhook.setHttpStatusCode(500);
        safeWebhook.setDeliveryStatus(WebhookDeliveryStatus.FAILED);
        safeWebhook.setRetryCount(1);

        when(webhookLogRepository.findByWebhookId("WH-SAFE")).thenReturn(Optional.of(safeWebhook));
        when(webhookLogRepository.save(any(WebhookLog.class))).thenAnswer(inv -> inv.getArgument(0));

        WebhookResponse response = webhookService.retryWebhook("WH-SAFE", true);

        assertThat(response.getDeliveryStatus()).isEqualTo(WebhookDeliveryStatus.SUCCESS);
        assertThat(response.getHttpStatusCode()).isEqualTo(200);
        assertThat(response.getRetryCount()).isEqualTo(2);
    }

    @Test
    @DisplayName("Should aggregate webhook summary metrics accurately")
    void shouldComputeWebhookSummary() {
        CallRecord call = new CallRecord();
        call.setCallId("CALL-1004");

        WebhookLog w1 = new WebhookLog();
        w1.setCallRecord(call);
        w1.setDestinationEndpoint("https://crm.local/hook");
        w1.setDeliveryStatus(WebhookDeliveryStatus.SUCCESS);
        w1.setHttpStatusCode(200);
        w1.setRetryCount(0);

        WebhookLog w2 = new WebhookLog();
        w2.setCallRecord(call);
        w2.setDestinationEndpoint("https://crm.local/hook");
        w2.setDeliveryStatus(WebhookDeliveryStatus.FAILED);
        w2.setHttpStatusCode(500);
        w2.setRetryCount(2);

        when(webhookLogRepository.findAll()).thenReturn(List.of(w1, w2));

        WebhookSummaryResponse summary = webhookService.getWebhookSummary();

        assertThat(summary.getTotalDeliveries()).isEqualTo(2);
        assertThat(summary.getSuccessfulDeliveries()).isEqualTo(1);
        assertThat(summary.getFailedDeliveries()).isEqualTo(1);
        assertThat(summary.getRepeatedFailureCount()).isEqualTo(1);
        assertThat(summary.getHttpStatusDistribution()).containsEntry("HTTP 500", 1L);
    }
}
