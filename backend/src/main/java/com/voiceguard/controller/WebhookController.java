package com.voiceguard.controller;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.voiceguard.dto.PagedResponse;
import com.voiceguard.dto.WebhookRequest;
import com.voiceguard.dto.WebhookResponse;
import com.voiceguard.dto.WebhookSummaryResponse;
import com.voiceguard.service.WebhookService;

import jakarta.validation.Valid;

/**
 * REST Controller for Webhook Monitoring endpoints (Module 6).
 */
@RestController
@RequestMapping("/api/webhooks")
public class WebhookController {

    private final WebhookService webhookService;

    public WebhookController(WebhookService webhookService) {
        this.webhookService = webhookService;
    }

    @PostMapping
    public ResponseEntity<WebhookResponse> recordWebhook(@Valid @RequestBody WebhookRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(webhookService.recordWebhook(request));
    }

    @GetMapping
    public ResponseEntity<PagedResponse<WebhookResponse>> getAllWebhooks(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "requestTimestamp"));
        return ResponseEntity.ok(webhookService.getAllWebhooks(pageable));
    }

    @GetMapping("/failed")
    public ResponseEntity<PagedResponse<WebhookResponse>> getFailedWebhooks(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "requestTimestamp"));
        return ResponseEntity.ok(webhookService.getFailedWebhooks(pageable));
    }

    @GetMapping("/summary")
    public ResponseEntity<WebhookSummaryResponse> getWebhookSummary() {
        return ResponseEntity.ok(webhookService.getWebhookSummary());
    }

    @PostMapping("/{webhookId}/retry")
    public ResponseEntity<WebhookResponse> retryWebhook(
            @PathVariable String webhookId,
            @RequestParam(defaultValue = "true") boolean simulateSuccess) {
        return ResponseEntity.ok(webhookService.retryWebhook(webhookId, simulateSuccess));
    }
}
