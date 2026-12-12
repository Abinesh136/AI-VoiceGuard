package com.voiceguard.service;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.voiceguard.dto.CallRequest;
import com.voiceguard.dto.CallResponse;
import com.voiceguard.dto.ImportResultResponse;
import com.voiceguard.dto.PagedResponse;
import com.voiceguard.entity.CallRecord;
import com.voiceguard.enums.CallStatus;
import com.voiceguard.exception.BadRequestException;
import com.voiceguard.exception.DuplicateResourceException;
import com.voiceguard.exception.ResourceNotFoundException;
import com.voiceguard.repository.CallRecordRepository;
import com.voiceguard.util.CsvCallParser;
import com.voiceguard.util.DtoMapper;

/**
 * Service handling Call Data Management (Module 1): registration, retrieval,
 * filtering, searching, updating, and JSON/CSV imports.
 */
@Service
public class CallService {

    private static final Logger log = LoggerFactory.getLogger(CallService.class);

    private final CallRecordRepository callRecordRepository;

    public CallService(CallRecordRepository callRecordRepository) {
        this.callRecordRepository = callRecordRepository;
    }

    @Transactional
    public CallResponse registerCall(CallRequest request) {
        String normalizedCallId = request.getCallId().trim();
        if (callRecordRepository.existsByCallId(normalizedCallId)) {
            throw new DuplicateResourceException("Call already exists with callId: " + normalizedCallId);
        }

        CallRecord entity = DtoMapper.toCallEntity(request);
        CallRecord saved = callRecordRepository.save(entity);
        log.info("Registered simulated call {} with status {}", saved.getCallId(), saved.getCallStatus());
        return DtoMapper.toCallResponse(saved);
    }

    @Transactional(readOnly = true)
    public PagedResponse<CallResponse> getCalls(
            CallStatus status,
            String agentId,
            String language,
            LocalDateTime startDate,
            LocalDateTime endDate,
            String search,
            Pageable pageable) {

        if (startDate != null && endDate != null && startDate.isAfter(endDate)) {
            throw new BadRequestException("startDate cannot be after endDate");
        }

        String normalizedAgent = blankToNull(agentId);
        String normalizedLanguage = blankToNull(language);
        String normalizedSearch = blankToNull(search);

        Page<CallResponse> page = callRecordRepository.searchCalls(
                status,
                normalizedAgent,
                normalizedLanguage,
                startDate,
                endDate,
                normalizedSearch,
                pageable).map(DtoMapper::toCallResponse);

        return PagedResponse.from(page);
    }

    @Transactional(readOnly = true)
    public CallResponse getCallByCallId(String callId) {
        CallRecord record = findCallEntityOrThrow(callId);
        return DtoMapper.toCallResponse(record);
    }

    @Transactional(readOnly = true)
    public PagedResponse<CallResponse> getFailedCalls(Pageable pageable) {
        return getCallsByStatus(CallStatus.FAILED, pageable);
    }

    @Transactional(readOnly = true)
    public PagedResponse<CallResponse> getCallsByStatus(CallStatus status, Pageable pageable) {
        Page<CallResponse> page = callRecordRepository.findByCallStatus(status, pageable)
                .map(DtoMapper::toCallResponse);
        return PagedResponse.from(page);
    }

    @Transactional
    public CallResponse updateCall(String callId, CallRequest request) {
        CallRecord existing = findCallEntityOrThrow(callId);
        String targetCallId = request.getCallId().trim();
        if (!existing.getCallId().equals(targetCallId) && callRecordRepository.existsByCallId(targetCallId)) {
            throw new DuplicateResourceException("Cannot rename callId; already exists: " + targetCallId);
        }

        DtoMapper.applyCallRequest(existing, request);
        CallRecord updated = callRecordRepository.save(existing);
        log.info("Updated call {} (status: {})", updated.getCallId(), updated.getCallStatus());
        return DtoMapper.toCallResponse(updated);
    }

    @Transactional
    public ImportResultResponse importCallsFromJson(List<CallRequest> requests) {
        if (requests == null || requests.isEmpty()) {
            throw new BadRequestException("Import list cannot be empty");
        }
        return importBatch(requests, new ArrayList<>(), requests.size());
    }

    @Transactional
    public ImportResultResponse importCallsFromCsv(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Uploaded CSV file is empty");
        }
        try {
            CsvCallParser.ParseResult result = CsvCallParser.parse(file.getInputStream());
            int totalRows = result.getCalls().size() + result.getErrors().size();
            return importBatch(result.getCalls(), new ArrayList<>(result.getErrors()), totalRows);
        } catch (IOException ex) {
            throw new BadRequestException("Unable to read uploaded CSV file: " + ex.getMessage());
        }
    }

    private ImportResultResponse importBatch(
            List<CallRequest> requests,
            List<String> errors,
            int totalReceived) {
        int importedCount = 0;

        for (CallRequest request : requests) {
            request.setSimulated(true);
            String callId = request.getCallId() != null ? request.getCallId().trim() : "";
            if (callId.isEmpty()) {
                errors.add("Skipped record with blank callId");
                continue;
            }
            if (callRecordRepository.existsByCallId(callId)) {
                errors.add("Skipped duplicate callId: " + callId);
                continue;
            }
            callRecordRepository.save(DtoMapper.toCallEntity(request));
            importedCount++;
        }

        int skippedCount = totalReceived - importedCount;
        log.info("Imported {} simulated calls ({} skipped)", importedCount, skippedCount);
        return new ImportResultResponse(totalReceived, importedCount, skippedCount, "SIMULATED_DATA", errors);
    }

    public CallRecord findCallEntityOrThrow(String callId) {
        return callRecordRepository.findByCallId(callId)
                .orElseThrow(() -> new ResourceNotFoundException("Call not found with callId: " + callId));
    }

    private String blankToNull(String value) {
        return (value == null || value.trim().isEmpty()) ? null : value.trim();
    }
}
