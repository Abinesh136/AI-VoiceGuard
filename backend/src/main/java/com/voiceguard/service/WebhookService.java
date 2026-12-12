package com.voiceguard.service;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.voiceguard.dto.PagedResponse;
import com.voiceguard.dto.WebhookRequest;
import com.voiceguard.dto.WebhookResponse;
import com.voiceguard.dto.WebhookSummaryResponse;
import com.voiceguard.dto.WebhookSummaryResponse.EndpointFailureStat;
import com.voiceguard.entity.CallRecord;
import com.voiceguard.entity.WebhookLog;
import com.voiceguard.enums.WebhookDeliveryStatus;
import com.voiceguard.exception.BadRequestException;
import com.voiceguard.exception.DuplicateResourceException;
import com.voiceguard.exception.ResourceNotFoundException;
import com.voiceguard.repository.CallRecordRepository;
import com.voiceguard.repository.WebhookLogRepository;
import com.voiceguard.util.DtoMapper;

/**
 * Service managing Webhook Monitoring, failure classification, and idempotency-safe retries (Module 6).
 */
@Service
public class WebhookService {

    private static final Logger log = LoggerFactory.getLogger(WebhookService.class);

    private final WebhookLogRepository webhookLogRepository;
    private final CallRecordRepository callRecordRepository;

    public WebhookService(
            WebhookLogRepository webhookLogRepository,
            CallRecordRepository callRecordRepository) {
        this.webhookLogRepository = webhookLogRepository;
        this.callRecordRepository = callRecordRepository;
    }

    @Transactional
    public WebhookResponse recordWebhook(WebhookRequest request) {
        CallRecord call = callRecordRepository.findByCallId(request.getCallId().trim())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Cannot log webhook; call not found with callId: " + request.getCallId()));

        if (request.getWebhookId() != null && !request.getWebhookId().isBlank()
                && webhookLogRepository.existsByWebhookId(request.getWebhookId().trim())) {
            throw new DuplicateResourceException("Webhook already exists with webhookId: " + request.getWebhookId());
        }

        WebhookLog entity = DtoMapper.toWebhookEntity(request, call);
        WebhookLog saved = webhookLogRepository.save(entity);
        log.info("Logged webhook {} for call {} -> status={} http={}",
                saved.getWebhookId(), call.getCallId(), saved.getDeliveryStatus(), saved.getHttpStatusCode());
        return DtoMapper.toWebhookResponse(saved);
    }

    @Transactional(readOnly = true)
    public PagedResponse<WebhookResponse> getAllWebhooks(Pageable pageable) {
        Page<WebhookResponse> page = webhookLogRepository.findAll(pageable)
                .map(DtoMapper::toWebhookResponse);
        return PagedResponse.from(page);
    }

    @Transactional(readOnly = true)
    public PagedResponse<WebhookResponse> getFailedWebhooks(Pageable pageable) {
        Page<WebhookResponse> page = webhookLogRepository.findByDeliveryStatusIn(
                List.of(WebhookDeliveryStatus.FAILED, WebhookDeliveryStatus.TIMEOUT, WebhookDeliveryStatus.RETRYING),
                pageable).map(DtoMapper::toWebhookResponse);
        return PagedResponse.from(page);
    }

    @Transactional
    public WebhookResponse retryWebhook(String webhookId, boolean simulateSuccess) {
        WebhookLog existing = webhookLogRepository.findByWebhookId(webhookId)
                .orElseThrow(() -> new ResourceNotFoundException("Webhook not found with webhookId: " + webhookId));

        if (existing.getDeliveryStatus() == WebhookDeliveryStatus.SUCCESS) {
            throw new BadRequestException("Webhook " + webhookId + " has already succeeded.");
        }

        boolean hasIdempotencyKey = existing.getIdempotencyKey() != null && !existing.getIdempotencyKey().isBlank();
        boolean isSafeMethod = "GET".equalsIgnoreCase(existing.getHttpMethod());
        if (!isSafeMethod && !hasIdempotencyKey) {
            throw new BadRequestException(
                    "Unsafe retry blocked: HTTP " + existing.getHttpMethod()
                            + " webhook without idempotencyKey cannot be retried automatically.");
        }

        existing.setRetryCount(existing.getRetryCount() + 1);
        existing.setRequestTimestamp(LocalDateTime.now());
        existing.setResponseTimestamp(LocalDateTime.now());

        if (simulateSuccess) {
            existing.setDeliveryStatus(WebhookDeliveryStatus.SUCCESS);
            existing.setHttpStatusCode(200);
            existing.setErrorDetails(null);
        } else {
            existing.setDeliveryStatus(WebhookDeliveryStatus.FAILED);
            existing.setHttpStatusCode(500);
            existing.setErrorDetails("Simulated retry failure (attempt #" + existing.getRetryCount() + ")");
        }

        WebhookLog updated = webhookLogRepository.save(existing);
        log.info("Retried idempotent webhook {} (attempt #{}, status={})",
                updated.getWebhookId(), updated.getRetryCount(), updated.getDeliveryStatus());
        return DtoMapper.toWebhookResponse(updated);
    }

    @Transactional(readOnly = true)
    public WebhookSummaryResponse getWebhookSummary() {
        List<WebhookLog> all = webhookLogRepository.findAll();

        long successful = 0;
        long failed = 0;
        long timeouts = 0;
        long totalRetries = 0;
        long repeatedFailures = 0;

        Map<String, Long> httpDist = new LinkedHashMap<>();
        Map<String, long[]> endpointMap = new LinkedHashMap<>();

        for (WebhookLog wh : all) {
            int retries = wh.getRetryCount() != null ? wh.getRetryCount() : 0;
            totalRetries += retries;

            if (wh.getDeliveryStatus() == WebhookDeliveryStatus.SUCCESS) {
                successful++;
            } else {
                if (wh.getDeliveryStatus() == WebhookDeliveryStatus.TIMEOUT) {
                    timeouts++;
                }
                failed++;
                if (retries >= 2) {
                    repeatedFailures++;
                }
                endpointMap.computeIfAbsent(wh.getDestinationEndpoint(), k -> new long[2]);
                endpointMap.get(wh.getDestinationEndpoint())[0]++;
                endpointMap.get(wh.getDestinationEndpoint())[1] += retries;
            }

            String key = wh.getHttpStatusCode() != null
                    ? "HTTP " + wh.getHttpStatusCode()
                    : wh.getDeliveryStatus().name();
            httpDist.merge(key, 1L, Long::sum);
        }

        List<EndpointFailureStat> failedEndpoints = endpointMap.entrySet().stream()
                .map(e -> new EndpointFailureStat(e.getKey(), e.getValue()[0], e.getValue()[1]))
                .sorted((a, b) -> Long.compare(b.getFailureCount(), a.getFailureCount()))
                .toList();

        WebhookSummaryResponse summary = new WebhookSummaryResponse();
        summary.setTotalDeliveries(all.size());
        summary.setSuccessfulDeliveries(successful);
        summary.setFailedDeliveries(failed);
        summary.setTimeoutDeliveries(timeouts);
        summary.setTotalRetryAttempts(totalRetries);
        summary.setRepeatedFailureCount(repeatedFailures);
        summary.setHttpStatusDistribution(httpDist);
        summary.setFailedEndpoints(failedEndpoints);
        return summary;
    }
}
