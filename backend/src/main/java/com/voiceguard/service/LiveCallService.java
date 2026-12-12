package com.voiceguard.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.voiceguard.dto.CallEventResponse;
import com.voiceguard.dto.CallResponse;
import com.voiceguard.dto.FailureResponse;
import com.voiceguard.dto.LiveCallEndRequest;
import com.voiceguard.dto.LiveCallStartRequest;
import com.voiceguard.dto.LiveTurnResponse;
import com.voiceguard.dto.LiveUtteranceRequest;
import com.voiceguard.dto.RcaReportResponse;
import com.voiceguard.entity.CallEvent;
import com.voiceguard.entity.CallRecord;
import com.voiceguard.entity.WebhookLog;
import com.voiceguard.enums.CallStatus;
import com.voiceguard.enums.ComponentType;
import com.voiceguard.enums.EventStatus;
import com.voiceguard.enums.FailureCategory;
import com.voiceguard.enums.WebhookDeliveryStatus;
import com.voiceguard.exception.BadRequestException;
import com.voiceguard.exception.ResourceNotFoundException;
import com.voiceguard.repository.CallEventRepository;
import com.voiceguard.repository.CallRecordRepository;
import com.voiceguard.repository.WebhookLogRepository;
import com.voiceguard.speech.SpeechAnalysisResult;
import com.voiceguard.speech.SpeechProcessingService;
import com.voiceguard.util.DtoMapper;

/**
 * Orchestrates live Voice AI call sessions:
 * Call Initiation -> Real-Time Speech Processing (ASR/WER/SNR/Intent) ->
 * LLM Response -> TTS Synthesis -> Live Failure Detection -> Live RCA -> SSE Broadcast.
 */
@Service
public class LiveCallService {

    private static final Logger log = LoggerFactory.getLogger(LiveCallService.class);

    public static final Set<String> SUPPORTED_FAULT_PROFILES = Set.of(
            "NONE", "NOISY_ASR", "LLM_TIMEOUT", "TTS_ERROR", "HIGH_LATENCY", "TELEPHONY_DROP"
    );

    private final CallRecordRepository callRecordRepository;
    private final CallEventRepository callEventRepository;
    private final WebhookLogRepository webhookLogRepository;
    private final SpeechProcessingService speechProcessingService;
    private final FailureService failureService;
    private final RcaService rcaService;
    private final CallStreamService callStreamService;

    public LiveCallService(
            CallRecordRepository callRecordRepository,
            CallEventRepository callEventRepository,
            WebhookLogRepository webhookLogRepository,
            SpeechProcessingService speechProcessingService,
            FailureService failureService,
            RcaService rcaService,
            CallStreamService callStreamService) {
        this.callRecordRepository = callRecordRepository;
        this.callEventRepository = callEventRepository;
        this.webhookLogRepository = webhookLogRepository;
        this.speechProcessingService = speechProcessingService;
        this.failureService = failureService;
        this.rcaService = rcaService;
        this.callStreamService = callStreamService;
    }

    @Transactional(readOnly = true)
    public List<CallResponse> getActiveCalls() {
        return callRecordRepository.findByCallStatusOrderByCallStartTimeDesc(CallStatus.IN_PROGRESS)
                .stream()
                .map(DtoMapper::toCallResponse)
                .toList();
    }

    @Transactional
    public CallResponse startCall(LiveCallStartRequest request) {
        String agentId = (request.getAgentId() != null && !request.getAgentId().isBlank())
                ? request.getAgentId().trim()
                : "AGENT-FLIGHT-01";
        String language = (request.getLanguage() != null && !request.getLanguage().isBlank())
                ? request.getLanguage().trim()
                : "en-IN";
        String customerRef = (request.getCustomerRef() != null && !request.getCustomerRef().isBlank())
                ? request.getCustomerRef().trim()
                : "CUST-LIVE-" + UUID.randomUUID().toString().substring(0, 4).toUpperCase(Locale.ROOT);

        LocalDateTime now = LocalDateTime.now().withNano(0);
        String callId = "CALL-LIVE-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT);

        CallRecord call = new CallRecord();
        call.setCallId(callId);
        call.setAgentId(agentId);
        call.setCustomerRef(customerRef);
        call.setCallStatus(CallStatus.IN_PROGRESS);
        call.setLanguage(language);
        call.setDurationSeconds(0);
        call.setTotalLatencyMs(0L);
        call.setCallCost(BigDecimal.ZERO.setScale(4, RoundingMode.HALF_UP));
        call.setCallStartTime(now);
        call.setSimulated(request.isSimulated());

        CallRecord saved = callRecordRepository.save(call);

        CallEvent startEvent = persistAndBroadcastEvent(
                saved,
                ComponentType.TELEPHONY,
                "CALL_STARTED",
                EventStatus.SUCCESS,
                42L,
                null,
                null,
                "{\"agentId\":\"" + agentId + "\",\"language\":\"" + language + "\"}",
                now
        );

        log.info("Started live call {} (agent={}, language={}, event={})",
                callId, agentId, language, startEvent.getEventId());
        return DtoMapper.toCallResponse(saved);
    }

    @Transactional
    public LiveTurnResponse processUtterance(String callId, LiveUtteranceRequest request) {
        CallRecord call = callRecordRepository.findByCallId(callId)
                .orElseThrow(() -> new ResourceNotFoundException("Live call not found with callId: " + callId));

        if (call.getCallStatus() != CallStatus.IN_PROGRESS) {
            throw new BadRequestException("Call " + callId + " is not active (status=" + call.getCallStatus() + ")");
        }

        String faultProfile = normalizeFaultProfile(request.getFaultProfile());
        LocalDateTime now = LocalDateTime.now().withNano(0);
        List<CallEventResponse> turnEvents = new ArrayList<>();

        // 1. Speech Processing & ASR Stage
        String referenceText = (request.getReferenceTranscript() != null && !request.getReferenceTranscript().isBlank())
                ? request.getReferenceTranscript().trim()
                : request.getSpokenText().trim();

        String asrTranscript = "NOISY_ASR".equals(faultProfile)
                ? speechProcessingService.simulateNoisyAsrCorruption(request.getSpokenText())
                : request.getSpokenText().trim();

        Double confidenceInput = "NOISY_ASR".equals(faultProfile) ? 0.42 : request.getAsrConfidence();
        Double snrInput = "NOISY_ASR".equals(faultProfile) ? 6.8 : request.getAudioSnrDb();

        SpeechAnalysisResult speech = speechProcessingService.analyzeUtterance(
                asrTranscript, referenceText, confidenceInput, snrInput, request.getAudioDurationMs());

        long asrLatencyMs = "NOISY_ASR".equals(faultProfile) ? 680L : 240L;
        boolean asrDegraded = !"HEALTHY".equals(speech.getQualityStatus());

        call.setReferenceTranscript(speech.getReferenceTranscript());
        call.setAsrTranscript(speech.getAsrTranscript());
        call.setAsrConfidence(speech.getAsrConfidence());
        call.setWordErrorRate(speech.getWordErrorRate());
        call.setAudioSnrDb(speech.getAudioSnrDb());
        call.setDetectedIntent(speech.getDetectedIntent());

        String speechPayload = String.format(
                Locale.ROOT,
                "{\"wer\":%.4f,\"confidence\":%.3f,\"snrDb\":%.1f,\"noiseLevel\":\"%s\",\"intent\":\"%s\",\"intentFlip\":%s}",
                speech.getWordErrorRate(), speech.getAsrConfidence(), speech.getAudioSnrDb(),
                speech.getNoiseLevel(), speech.getDetectedIntent(), speech.isIntentFlipDetected()
        );

        CallEvent asrEvent = persistAndBroadcastEvent(
                call,
                ComponentType.ASR,
                asrDegraded ? "TRANSCRIPTION_MISMATCH" : "TRANSCRIPTION_COMPLETED",
                asrDegraded ? EventStatus.WARNING : EventStatus.SUCCESS,
                asrLatencyMs,
                asrDegraded ? "ASR_LOW_CONFIDENCE_MISMATCH" : null,
                asrDegraded ? speech.getDiagnosticSummary() : null,
                speechPayload,
                now
        );
        turnEvents.add(DtoMapper.toEventResponse(asrEvent));

        if (asrDegraded) {
            call.setFailureReason(speech.getDiagnosticSummary());
        }

        // 2. LLM Reasoning & 3. TTS Synthesis Stages
        long llmLatencyMs;
        long ttsLatencyMs = 0L;
        String agentReply = null;

        if ("LLM_TIMEOUT".equals(faultProfile)) {
            llmLatencyMs = 2280L;
            call.setFailureReason("LLM gateway timed out during live inference (" + llmLatencyMs + "ms)");

            CallEvent llmEvent = persistAndBroadcastEvent(
                    call,
                    ComponentType.LLM,
                    "INFERENCE_TIMEOUT",
                    EventStatus.TIMEOUT,
                    llmLatencyMs,
                    "LLM_GATEWAY_TIMEOUT",
                    "Upstream LLM inference timed out after " + llmLatencyMs + "ms",
                    null,
                    now.plusSeconds(1)
            );
            turnEvents.add(DtoMapper.toEventResponse(llmEvent));

            CallEvent ttsEvent = persistAndBroadcastEvent(
                    call,
                    ComponentType.TTS,
                    "SYNTHESIS_ABORTED",
                    EventStatus.ERROR,
                    18L,
                    "TTS_SKIPPED_UPSTREAM_TIMEOUT",
                    "No LLM text payload available for live TTS synthesis",
                    null,
                    now.plusSeconds(2)
            );
            turnEvents.add(DtoMapper.toEventResponse(ttsEvent));
            ttsLatencyMs = 18L;
        } else {
            llmLatencyMs = "HIGH_LATENCY".equals(faultProfile) ? 1680L : 310L;
            agentReply = speechProcessingService.generateAgentReply(
                    call.getAgentId(), speech.getDetectedIntent(), speech.getAsrTranscript());
            call.setLlmResponse(agentReply);

            boolean highLlmLatency = "HIGH_LATENCY".equals(faultProfile);
            CallEvent llmEvent = persistAndBroadcastEvent(
                    call,
                    ComponentType.LLM,
                    "RESPONSE_GENERATED",
                    highLlmLatency ? EventStatus.WARNING : EventStatus.SUCCESS,
                    llmLatencyMs,
                    highLlmLatency ? "LATENCY_SPIKE" : null,
                    highLlmLatency ? "Live LLM inference latency spiked to " + llmLatencyMs + "ms" : null,
                    null,
                    now.plusSeconds(1)
            );
            turnEvents.add(DtoMapper.toEventResponse(llmEvent));

            if ("TTS_ERROR".equals(faultProfile)) {
                ttsLatencyMs = 940L;
                call.setFailureReason("TTS neural voice synthesizer returned HTTP 503 during live playback");
                CallEvent ttsEvent = persistAndBroadcastEvent(
                        call,
                        ComponentType.TTS,
                        "SYNTHESIS_FAILED",
                        EventStatus.ERROR,
                        ttsLatencyMs,
                        "TTS_SYNTH_503",
                        "Live neural voice synthesizer unavailable for language " + call.getLanguage(),
                        null,
                        now.plusSeconds(2)
                );
                turnEvents.add(DtoMapper.toEventResponse(ttsEvent));
            } else {
                ttsLatencyMs = 185L;
                CallEvent ttsEvent = persistAndBroadcastEvent(
                        call,
                        ComponentType.TTS,
                        "AUDIO_SYNTHESIZED",
                        EventStatus.SUCCESS,
                        ttsLatencyMs,
                        null,
                        null,
                        null,
                        now.plusSeconds(2)
                );
                turnEvents.add(DtoMapper.toEventResponse(ttsEvent));
            }
        }

        // 4. Optional Mid-Call Telephony Drop
        if ("TELEPHONY_DROP".equals(faultProfile)) {
            call.setCallStatus(CallStatus.DROPPED);
            call.setCallEndTime(now.plusSeconds(3));
            call.setFailureReason("SIP trunk disconnected unexpectedly during live call (RTP media timeout)");
            CallEvent telEvent = persistAndBroadcastEvent(
                    call,
                    ComponentType.TELEPHONY,
                    "SIP_DISCONNECT",
                    EventStatus.ERROR,
                    410L,
                    "SIP_BYE_UNEXPECTED",
                    "Carrier SIP session dropped due to RTP media timeout",
                    null,
                    now.plusSeconds(3)
            );
            turnEvents.add(DtoMapper.toEventResponse(telEvent));
        }

        long turnLatencyMs = asrLatencyMs + llmLatencyMs + ttsLatencyMs;
        int elapsedSec = Math.max(1, (int) Duration.between(call.getCallStartTime(), LocalDateTime.now()).getSeconds());
        call.setDurationSeconds(elapsedSec);
        call.setTotalLatencyMs(Math.max(call.getTotalLatencyMs(), turnLatencyMs));
        call.setCallCost(calcCost(elapsedSec));
        if (turnLatencyMs > 1500L && (call.getFailureReason() == null || call.getFailureReason().isBlank())) {
            call.setFailureReason("Live conversational turn latency (" + turnLatencyMs + "ms) exceeded SLA threshold");
        }
        CallRecord savedCall = callRecordRepository.save(call);

        // 5. Real-Time Failure Detection & Instant RCA
        List<FailureResponse> detectedFailures = failureService.detectFailuresForCall(savedCall.getCallId());
        detectedFailures.forEach(callStreamService::broadcastFailure);

        RcaReportResponse rcaReport = null;
        if (!detectedFailures.isEmpty() && request.isAutoRunRca()) {
            rcaReport = rcaService.analyzeCall(savedCall.getCallId());
            callStreamService.broadcastRca(rcaReport);
        }

        LiveTurnResponse response = new LiveTurnResponse();
        response.setCall(DtoMapper.toCallResponse(savedCall));
        response.setSpeechAnalysis(speech);
        response.setAgentReply(agentReply);
        response.setEvents(turnEvents);
        response.setDetectedFailures(detectedFailures);
        response.setRcaReport(rcaReport);
        response.setTurnLatencyMs(turnLatencyMs);
        response.setFaultProfileApplied(faultProfile);
        return response;
    }

    @Transactional
    public LiveTurnResponse endCall(String callId, LiveCallEndRequest request) {
        CallRecord call = callRecordRepository.findByCallId(callId)
                .orElseThrow(() -> new ResourceNotFoundException("Live call not found with callId: " + callId));

        LiveCallEndRequest opts = request != null ? request : new LiveCallEndRequest();
        LocalDateTime endTime = LocalDateTime.now().withNano(0);
        int durationSec = Math.max(1, (int) Duration.between(call.getCallStartTime(), endTime).getSeconds());

        List<CallEventResponse> endEvents = new ArrayList<>();

        if (call.getCallStatus() == CallStatus.IN_PROGRESS) {
            if (opts.isDropped()) {
                call.setCallStatus(CallStatus.DROPPED);
                String reason = (opts.getDisconnectReason() != null && !opts.getDisconnectReason().isBlank())
                        ? opts.getDisconnectReason().trim()
                        : "Live telephony session disconnected abruptly";
                call.setFailureReason(reason);
                CallEvent dropEvent = persistAndBroadcastEvent(
                        call, ComponentType.TELEPHONY, "SIP_DISCONNECT", EventStatus.ERROR,
                        390L, "SIP_BYE_UNEXPECTED", reason, null, endTime);
                endEvents.add(DtoMapper.toEventResponse(dropEvent));
            } else {
                CallEvent completeEvent = persistAndBroadcastEvent(
                        call, ComponentType.TELEPHONY, "CALL_COMPLETED", EventStatus.SUCCESS,
                        48L, null, null, null, endTime);
                endEvents.add(DtoMapper.toEventResponse(completeEvent));
            }
        }

        if (opts.isTriggerWebhook()) {
            WebhookLog wh = new WebhookLog();
            wh.setWebhookId("WH-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT));
            wh.setCallRecord(call);
            wh.setDestinationEndpoint("https://sim-crm.voiceguard.local/webhooks/call-completed");
            wh.setHttpMethod("POST");
            wh.setIdempotencyKey("idem-" + call.getCallId());
            wh.setRequestTimestamp(endTime.plusSeconds(1));
            wh.setResponseTimestamp(endTime.plusSeconds(2));
            if (opts.isSimulateWebhookFailure()) {
                wh.setHttpStatusCode(500);
                wh.setDeliveryStatus(WebhookDeliveryStatus.FAILED);
                wh.setRetryCount(2);
                wh.setErrorDetails("Downstream CRM returned HTTP 500 during live post-call sync");
                webhookLogRepository.save(wh);
                CallEvent whEvent = persistAndBroadcastEvent(
                        call, ComponentType.WEBHOOK, "WEBHOOK_DELIVERY_FAILED", EventStatus.ERROR,
                        420L, "HTTP_500", wh.getErrorDetails(), null, endTime.plusSeconds(1));
                endEvents.add(DtoMapper.toEventResponse(whEvent));
            } else {
                wh.setHttpStatusCode(200);
                wh.setDeliveryStatus(WebhookDeliveryStatus.SUCCESS);
                wh.setRetryCount(0);
                webhookLogRepository.save(wh);
                CallEvent whEvent = persistAndBroadcastEvent(
                        call, ComponentType.WEBHOOK, "WEBHOOK_DELIVERED", EventStatus.SUCCESS,
                        88L, null, null, null, endTime.plusSeconds(1));
                endEvents.add(DtoMapper.toEventResponse(whEvent));
            }
        }

        call.setCallEndTime(endTime);
        call.setDurationSeconds(durationSec);
        call.setCallCost(calcCost(durationSec));
        callRecordRepository.save(call);

        List<FailureResponse> detectedFailures = failureService.detectFailuresForCall(call.getCallId());
        detectedFailures.forEach(callStreamService::broadcastFailure);

        if (call.getCallStatus() == CallStatus.IN_PROGRESS) {
            boolean hasCoreFailure = detectedFailures.stream().anyMatch(f ->
                    f.getFailureCategory() != FailureCategory.WEBHOOK_FAILURE
                            && f.getFailureCategory() != FailureCategory.HIGH_LATENCY);
            call.setCallStatus(hasCoreFailure ? CallStatus.FAILED : CallStatus.SUCCESS);
            callRecordRepository.save(call);
        }

        RcaReportResponse rcaReport = null;
        if (!detectedFailures.isEmpty()) {
            rcaReport = rcaService.analyzeCall(call.getCallId());
            callStreamService.broadcastRca(rcaReport);
        }

        LiveTurnResponse response = new LiveTurnResponse();
        response.setCall(DtoMapper.toCallResponse(call));
        response.setEvents(endEvents);
        response.setDetectedFailures(detectedFailures);
        response.setRcaReport(rcaReport);
        response.setTurnLatencyMs(call.getTotalLatencyMs());
        response.setFaultProfileApplied(opts.isDropped() ? "TELEPHONY_DROP"
                : (opts.isSimulateWebhookFailure() ? "WEBHOOK_500" : "NONE"));
        return response;
    }

    private CallEvent persistAndBroadcastEvent(
            CallRecord call,
            ComponentType component,
            String eventType,
            EventStatus status,
            Long latencyMs,
            String errorCode,
            String errorMessage,
            String payload,
            LocalDateTime timestamp) {
        CallEvent event = new CallEvent();
        event.setEventId("EVT-" + component.name() + "-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT));
        event.setCallRecord(call);
        event.setComponent(component);
        event.setEventType(eventType);
        event.setEventStatus(status);
        event.setLatencyMs(latencyMs);
        event.setErrorCode(errorCode);
        event.setErrorMessage(errorMessage);
        event.setEventPayload(payload);
        event.setEventTimestamp(timestamp);

        CallEvent saved = callEventRepository.save(event);
        callStreamService.broadcastEvent(DtoMapper.toEventResponse(saved));
        return saved;
    }

    private String normalizeFaultProfile(String raw) {
        if (raw == null || raw.isBlank()) {
            return "NONE";
        }
        String normalized = raw.trim().toUpperCase(Locale.ROOT);
        if (!SUPPORTED_FAULT_PROFILES.contains(normalized)) {
            throw new BadRequestException("Unsupported faultProfile '" + normalized
                    + "'. Supported values: " + String.join(", ", SUPPORTED_FAULT_PROFILES));
        }
        return normalized;
    }

    private BigDecimal calcCost(int durationSeconds) {
        return BigDecimal.valueOf(durationSeconds * 0.00085).setScale(4, RoundingMode.HALF_UP);
    }
}
