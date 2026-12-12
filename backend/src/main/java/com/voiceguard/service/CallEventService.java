package com.voiceguard.service;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.voiceguard.dto.CallEventRequest;
import com.voiceguard.dto.CallEventResponse;
import com.voiceguard.entity.CallEvent;
import com.voiceguard.entity.CallRecord;
import com.voiceguard.exception.DuplicateResourceException;
import com.voiceguard.exception.ResourceNotFoundException;
import com.voiceguard.repository.CallEventRepository;
import com.voiceguard.repository.CallRecordRepository;
import com.voiceguard.util.DtoMapper;

/**
 * Service handling Call Event Management (Module 2) across ASR, LLM, TTS,
 * TELEPHONY, and WEBHOOK pipeline stages.
 */
@Service
public class CallEventService {

    private static final Logger log = LoggerFactory.getLogger(CallEventService.class);

    private final CallEventRepository callEventRepository;
    private final CallRecordRepository callRecordRepository;
    private final CallStreamService callStreamService;

    public CallEventService(
            CallEventRepository callEventRepository,
            CallRecordRepository callRecordRepository) {
        this(callEventRepository, callRecordRepository, null);
    }

    @org.springframework.beans.factory.annotation.Autowired
    public CallEventService(
            CallEventRepository callEventRepository,
            CallRecordRepository callRecordRepository,
            CallStreamService callStreamService) {
        this.callEventRepository = callEventRepository;
        this.callRecordRepository = callRecordRepository;
        this.callStreamService = callStreamService;
    }

    @Transactional
    public CallEventResponse recordEvent(CallEventRequest request) {
        CallRecord callRecord = callRecordRepository.findByCallId(request.getCallId().trim())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Cannot record event; call not found with callId: " + request.getCallId()));

        if (request.getEventId() != null && !request.getEventId().isBlank()
                && callEventRepository.existsByEventId(request.getEventId().trim())) {
            throw new DuplicateResourceException("Event already exists with eventId: " + request.getEventId());
        }

        CallEvent entity = DtoMapper.toEventEntity(request, callRecord);
        CallEvent saved = callEventRepository.save(entity);
        log.debug("Recorded {} event {} for call {} (status: {})",
                saved.getComponent(), saved.getEventId(), callRecord.getCallId(), saved.getEventStatus());
        CallEventResponse response = DtoMapper.toEventResponse(saved);
        if (callStreamService != null) {
            callStreamService.broadcastEvent(response);
        }
        return response;
    }

    @Transactional(readOnly = true)
    public List<CallEventResponse> getEventsByCallId(String callId) {
        if (!callRecordRepository.existsByCallId(callId)) {
            throw new ResourceNotFoundException("Call not found with callId: " + callId);
        }

        return callEventRepository.findByCallRecordCallIdOrderByEventTimestampAsc(callId)
                .stream()
                .map(DtoMapper::toEventResponse)
                .toList();
    }
}
