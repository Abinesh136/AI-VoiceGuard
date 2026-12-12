package com.voiceguard.util;

import java.util.List;
import java.util.UUID;

import com.voiceguard.dto.CallEventRequest;
import com.voiceguard.dto.CallEventResponse;
import com.voiceguard.dto.CallRequest;
import com.voiceguard.dto.CallResponse;
import com.voiceguard.dto.FailureResponse;
import com.voiceguard.dto.InvestigationNoteResponse;
import com.voiceguard.dto.RcaReportResponse;
import com.voiceguard.dto.WebhookRequest;
import com.voiceguard.dto.WebhookResponse;
import com.voiceguard.entity.CallEvent;
import com.voiceguard.entity.CallRecord;
import com.voiceguard.entity.FailureRecord;
import com.voiceguard.entity.InvestigationNote;
import com.voiceguard.entity.RcaReport;
import com.voiceguard.entity.WebhookLog;
import com.voiceguard.enums.WebhookDeliveryStatus;

/**
 * Centralized entity-to-DTO and DTO-to-entity mapping utility to avoid duplicate mapping logic.
 */
public final class DtoMapper {

    private DtoMapper() {
    }

    public static CallRecord toCallEntity(CallRequest request) {
        CallRecord entity = new CallRecord();
        applyCallRequest(entity, request);
        return entity;
    }

    public static void applyCallRequest(CallRecord entity, CallRequest request) {
        entity.setCallId(request.getCallId().trim());
        entity.setAgentId(request.getAgentId().trim());
        entity.setCustomerRef(request.getCustomerRef().trim());
        entity.setCallStatus(request.getCallStatus());
        entity.setLanguage(request.getLanguage().trim());
        entity.setDurationSeconds(request.getDurationSeconds());
        entity.setTotalLatencyMs(request.getTotalLatencyMs());
        entity.setCallCost(request.getCallCost());
        entity.setCallStartTime(request.getCallStartTime());
        entity.setCallEndTime(request.getCallEndTime());
        entity.setFailureReason(request.getFailureReason());
        entity.setReferenceTranscript(request.getReferenceTranscript());
        entity.setAsrTranscript(request.getAsrTranscript());
        entity.setLlmResponse(request.getLlmResponse());
        entity.setSimulated(request.isSimulated());
    }

    public static CallResponse toCallResponse(CallRecord entity) {
        CallResponse response = new CallResponse();
        response.setId(entity.getId());
        response.setCallId(entity.getCallId());
        response.setAgentId(entity.getAgentId());
        response.setCustomerRef(entity.getCustomerRef());
        response.setCallStatus(entity.getCallStatus());
        response.setLanguage(entity.getLanguage());
        response.setDurationSeconds(entity.getDurationSeconds());
        response.setTotalLatencyMs(entity.getTotalLatencyMs());
        response.setCallCost(entity.getCallCost());
        response.setCallStartTime(entity.getCallStartTime());
        response.setCallEndTime(entity.getCallEndTime());
        response.setFailureReason(entity.getFailureReason());
        response.setReferenceTranscript(entity.getReferenceTranscript());
        response.setAsrTranscript(entity.getAsrTranscript());
        response.setLlmResponse(entity.getLlmResponse());
        response.setAsrConfidence(entity.getAsrConfidence());
        response.setWordErrorRate(entity.getWordErrorRate());
        response.setAudioSnrDb(entity.getAudioSnrDb());
        response.setDetectedIntent(entity.getDetectedIntent());
        response.setSimulated(entity.isSimulated());
        String originLabel = entity.isSimulated()
                ? "SIMULATED_DATA"
                : (entity.getCallId() != null && entity.getCallId().startsWith("CALL-LIVE-")
                        ? "LIVE_SESSION"
                        : "EXTERNAL_IMPORT");
        response.setDataOriginLabel(originLabel);
        response.setCreatedAt(entity.getCreatedAt());
        response.setUpdatedAt(entity.getUpdatedAt());
        return response;
    }

    public static CallEvent toEventEntity(CallEventRequest request, CallRecord callRecord) {
        CallEvent entity = new CallEvent();
        String eventId = (request.getEventId() != null && !request.getEventId().isBlank())
                ? request.getEventId().trim()
                : "EVT-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        entity.setEventId(eventId);
        entity.setCallRecord(callRecord);
        entity.setComponent(request.getComponent());
        entity.setEventType(request.getEventType().trim());
        entity.setEventStatus(request.getEventStatus());
        entity.setLatencyMs(request.getLatencyMs());
        entity.setErrorCode(request.getErrorCode());
        entity.setErrorMessage(request.getErrorMessage());
        entity.setEventPayload(request.getEventPayload());
        entity.setEventTimestamp(request.getEventTimestamp());
        return entity;
    }

    public static CallEventResponse toEventResponse(CallEvent entity) {
        CallEventResponse response = new CallEventResponse();
        response.setId(entity.getId());
        response.setEventId(entity.getEventId());
        response.setCallId(entity.getCallRecord().getCallId());
        response.setComponent(entity.getComponent());
        response.setEventType(entity.getEventType());
        response.setEventStatus(entity.getEventStatus());
        response.setLatencyMs(entity.getLatencyMs());
        response.setErrorCode(entity.getErrorCode());
        response.setErrorMessage(entity.getErrorMessage());
        response.setEventPayload(entity.getEventPayload());
        response.setEventTimestamp(entity.getEventTimestamp());
        response.setCreatedAt(entity.getCreatedAt());
        return response;
    }

    public static FailureResponse toFailureResponse(FailureRecord entity) {
        FailureResponse response = new FailureResponse();
        response.setId(entity.getId());
        response.setFailureId(entity.getFailureId());
        response.setCallId(entity.getCallRecord().getCallId());
        response.setComponent(entity.getComponent());
        response.setFailureCategory(entity.getFailureCategory());
        response.setSeverity(entity.getSeverity());
        response.setErrorDescription(entity.getErrorDescription());
        response.setAutomatedDetection(entity.isAutomatedDetection());
        response.setDetectionTimestamp(entity.getDetectionTimestamp());
        response.setInvestigationStatus(entity.getInvestigationStatus());
        response.setCreatedAt(entity.getCreatedAt());
        return response;
    }

    public static WebhookLog toWebhookEntity(WebhookRequest request, CallRecord callRecord) {
        WebhookLog entity = new WebhookLog();
        String webhookId = (request.getWebhookId() != null && !request.getWebhookId().isBlank())
                ? request.getWebhookId().trim()
                : "WH-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        entity.setWebhookId(webhookId);
        entity.setCallRecord(callRecord);
        entity.setDestinationEndpoint(request.getDestinationEndpoint().trim());
        entity.setHttpMethod(request.getHttpMethod() != null && !request.getHttpMethod().isBlank()
                ? request.getHttpMethod().trim().toUpperCase()
                : "POST");
        entity.setIdempotencyKey(request.getIdempotencyKey());
        entity.setHttpStatusCode(request.getHttpStatusCode());
        entity.setDeliveryStatus(request.getDeliveryStatus());
        entity.setRetryCount(request.getRetryCount());
        entity.setRequestTimestamp(request.getRequestTimestamp());
        entity.setResponseTimestamp(request.getResponseTimestamp());
        entity.setErrorDetails(request.getErrorDetails());
        return entity;
    }

    public static WebhookResponse toWebhookResponse(WebhookLog entity) {
        WebhookResponse response = new WebhookResponse();
        response.setId(entity.getId());
        response.setWebhookId(entity.getWebhookId());
        response.setCallId(entity.getCallRecord().getCallId());
        response.setDestinationEndpoint(entity.getDestinationEndpoint());
        response.setHttpMethod(entity.getHttpMethod());
        response.setIdempotencyKey(entity.getIdempotencyKey());
        boolean safeRetry = "GET".equalsIgnoreCase(entity.getHttpMethod())
                || (entity.getIdempotencyKey() != null && !entity.getIdempotencyKey().isBlank());
        response.setIdempotentSafeToRetry(safeRetry);
        response.setHttpStatusCode(entity.getHttpStatusCode());
        response.setDeliveryStatus(entity.getDeliveryStatus());
        response.setRetryCount(entity.getRetryCount());
        response.setRequestTimestamp(entity.getRequestTimestamp());
        response.setResponseTimestamp(entity.getResponseTimestamp());
        response.setErrorDetails(entity.getErrorDetails());
        response.setFailureClassification(classifyWebhookError(entity));
        response.setCreatedAt(entity.getCreatedAt());
        return response;
    }

    private static String classifyWebhookError(WebhookLog log) {
        if (log.getDeliveryStatus() == WebhookDeliveryStatus.SUCCESS) {
            return "DELIVERED";
        }
        if (log.getDeliveryStatus() == WebhookDeliveryStatus.TIMEOUT) {
            return "TIMEOUT_ERROR";
        }
        Integer code = log.getHttpStatusCode();
        if (code == null) {
            return "NETWORK_OR_UNKNOWN_ERROR";
        }
        if (code == 400) {
            return "HTTP_400_BAD_REQUEST";
        }
        if (code == 401 || code == 403) {
            return "HTTP_401_UNAUTHORIZED";
        }
        if (code == 404) {
            return "HTTP_404_NOT_FOUND";
        }
        if (code >= 500) {
            return "HTTP_500_SERVER_ERROR";
        }
        return "HTTP_" + code + "_ERROR";
    }

    public static RcaReportResponse toRcaReportResponse(RcaReport entity, List<InvestigationNote> notes) {
        RcaReportResponse response = new RcaReportResponse();
        response.setId(entity.getId());
        response.setReportId(entity.getReportId());
        response.setCallId(entity.getCallRecord().getCallId());
        response.setProblemDescription(entity.getProblemDescription());
        response.setAffectedComponent(entity.getAffectedComponent());
        response.setFailureCategory(entity.getFailureCategory());
        response.setSuspectedRootCause(entity.getSuspectedRootCause());
        response.setVerifiedRootCause(entity.getVerifiedRootCause());
        response.setSupportingEvidence(entity.getSupportingEvidence());
        response.setConfidenceScore(entity.getConfidenceScore());
        response.setSeverity(entity.getSeverity());
        response.setCustomerImpact(entity.getCustomerImpact());
        response.setRecommendedAction(entity.getRecommendedAction());
        response.setVerificationResults(entity.getVerificationResults());
        response.setResolutionStatus(entity.getResolutionStatus());
        response.setHumanVerified(entity.isHumanVerified());
        response.setInvestigationTimestamp(entity.getInvestigationTimestamp());
        response.setNotes(notes.stream().map(DtoMapper::toNoteResponse).toList());
        return response;
    }

    public static InvestigationNoteResponse toNoteResponse(InvestigationNote note) {
        InvestigationNoteResponse response = new InvestigationNoteResponse();
        response.setId(note.getId());
        response.setAuthor(note.getAuthor());
        response.setNoteContent(note.getNoteContent());
        response.setVerificationNote(note.isVerificationNote());
        response.setCreatedAt(note.getCreatedAt());
        return response;
    }
}
