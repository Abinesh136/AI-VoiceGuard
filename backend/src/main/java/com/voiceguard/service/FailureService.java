package com.voiceguard.service;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.voiceguard.analyzer.FailureDetectionEngine;
import com.voiceguard.dto.FailureResponse;
import com.voiceguard.dto.PagedResponse;
import com.voiceguard.entity.CallEvent;
import com.voiceguard.entity.CallRecord;
import com.voiceguard.entity.FailureRecord;
import com.voiceguard.entity.WebhookLog;
import com.voiceguard.enums.ComponentType;
import com.voiceguard.enums.FailureCategory;
import com.voiceguard.enums.RcaStatus;
import com.voiceguard.exception.ResourceNotFoundException;
import com.voiceguard.repository.CallEventRepository;
import com.voiceguard.repository.CallRecordRepository;
import com.voiceguard.repository.FailureRecordRepository;
import com.voiceguard.repository.WebhookLogRepository;
import com.voiceguard.util.DtoMapper;

/**
 * Service coordinating rule-based failure detection and failure query operations (Module 3).
 */
@Service
public class FailureService {

    private static final Logger log = LoggerFactory.getLogger(FailureService.class);

    private final FailureDetectionEngine failureDetectionEngine;
    private final FailureRecordRepository failureRecordRepository;
    private final CallRecordRepository callRecordRepository;
    private final CallEventRepository callEventRepository;
    private final WebhookLogRepository webhookLogRepository;

    public FailureService(
            FailureDetectionEngine failureDetectionEngine,
            FailureRecordRepository failureRecordRepository,
            CallRecordRepository callRecordRepository,
            CallEventRepository callEventRepository,
            WebhookLogRepository webhookLogRepository) {
        this.failureDetectionEngine = failureDetectionEngine;
        this.failureRecordRepository = failureRecordRepository;
        this.callRecordRepository = callRecordRepository;
        this.callEventRepository = callEventRepository;
        this.webhookLogRepository = webhookLogRepository;
    }

    @Transactional
    public List<FailureResponse> detectFailuresForCall(String callId) {
        CallRecord call = callRecordRepository.findByCallId(callId)
                .orElseThrow(() -> new ResourceNotFoundException("Call not found with callId: " + callId));

        List<CallEvent> events = callEventRepository.findByCallRecordCallIdOrderByEventTimestampAsc(callId);
        List<WebhookLog> webhooks = webhookLogRepository.findByCallRecordCallIdOrderByRequestTimestampAsc(callId);

        List<FailureRecord> existing = failureRecordRepository.findByCallRecordCallIdOrderByDetectionTimestampAsc(callId);
        List<FailureRecord> detected = failureDetectionEngine.evaluate(call, events, webhooks);

        for (FailureRecord candidate : detected) {
            boolean alreadyExists = existing.stream()
                    .anyMatch(e -> e.getFailureCategory() == candidate.getFailureCategory());
            if (!alreadyExists) {
                failureRecordRepository.save(candidate);
            }
        }

        List<FailureRecord> currentFailures = failureRecordRepository
                .findByCallRecordCallIdOrderByDetectionTimestampAsc(callId);
        log.info("Failure detection completed for call {}: {} failures recorded", callId, currentFailures.size());
        return currentFailures.stream().map(DtoMapper::toFailureResponse).toList();
    }

    @Transactional(readOnly = true)
    public PagedResponse<FailureResponse> getFailures(
            FailureCategory category,
            RcaStatus status,
            Pageable pageable) {
        Page<FailureRecord> page;
        if (category != null) {
            page = failureRecordRepository.findByFailureCategory(category, pageable);
        } else if (status != null) {
            page = failureRecordRepository.findByInvestigationStatus(status, pageable);
        } else {
            page = failureRecordRepository.findAll(pageable);
        }
        return PagedResponse.from(page.map(DtoMapper::toFailureResponse));
    }

    @Transactional(readOnly = true)
    public FailureResponse getFailureById(String idOrFailureId) {
        FailureRecord record = failureRecordRepository.findByFailureId(idOrFailureId)
                .or(() -> tryFindByNumericId(idOrFailureId))
                .orElseThrow(() -> new ResourceNotFoundException("Failure not found with id: " + idOrFailureId));
        return DtoMapper.toFailureResponse(record);
    }

    @Transactional(readOnly = true)
    public PagedResponse<FailureResponse> getFailuresByComponent(ComponentType component, Pageable pageable) {
        Page<FailureResponse> page = failureRecordRepository.findByComponent(component, pageable)
                .map(DtoMapper::toFailureResponse);
        return PagedResponse.from(page);
    }

    private java.util.Optional<FailureRecord> tryFindByNumericId(String idStr) {
        try {
            long numericId = Long.parseLong(idStr);
            return failureRecordRepository.findById(numericId);
        } catch (NumberFormatException ex) {
            return java.util.Optional.empty();
        }
    }
}
