package com.voiceguard.util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.voiceguard.analyzer.FailureDetectionEngine;
import com.voiceguard.config.VoiceGuardProperties;
import com.voiceguard.dto.CallEventResponse;
import com.voiceguard.dto.FailureResponse;
import com.voiceguard.dto.RcaReportResponse;
import com.voiceguard.dto.SimulateFailureRequest;
import com.voiceguard.dto.SimulationResultResponse;
import com.voiceguard.entity.CallEvent;
import com.voiceguard.entity.CallRecord;
import com.voiceguard.entity.FailureRecord;
import com.voiceguard.entity.InvestigationNote;
import com.voiceguard.entity.RcaReport;
import com.voiceguard.entity.WebhookLog;
import com.voiceguard.enums.CallStatus;
import com.voiceguard.enums.ComponentType;
import com.voiceguard.enums.EventStatus;
import com.voiceguard.enums.RcaStatus;
import com.voiceguard.enums.WebhookDeliveryStatus;
import com.voiceguard.exception.BadRequestException;
import com.voiceguard.rca.RootCauseAnalyzer;
import com.voiceguard.repository.CallRecordRepository;
import com.voiceguard.repository.FailureRecordRepository;
import com.voiceguard.repository.RcaReportRepository;
import com.voiceguard.service.CallStreamService;
import com.voiceguard.service.FailureService;
import com.voiceguard.service.RcaService;

/**
 * Generates internally consistent simulated Voice AI call records, component event timelines,
 * webhook delivery logs, automated failure records, and sample RCA reports.
 * All generated records are explicitly marked as simulated data (no external PII or production claims).
 */
@Component
public class SampleDataGenerator implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(SampleDataGenerator.class);

    private static final List<String> AGENTS = List.of(
            "AGENT-FLIGHT-01", "AGENT-SUPPORT-02", "AGENT-BILLING-03", "AGENT-ORDERS-04", "AGENT-BOOKING-05");
    private static final List<String> LANGUAGES = List.of("en-IN", "en-US", "hi-IN", "ta-IN", "es-ES");
    private static final List<String> WEBHOOK_ENDPOINTS = List.of(
            "https://sim-crm.voiceguard.local/webhooks/call-completed",
            "https://sim-orders.voiceguard.local/api/v1/events",
            "https://sim-billing.voiceguard.local/callbacks/voice-status");

    public static final List<String> SUPPORTED_SCENARIOS = List.of(
            "ASR_MISMATCH",
            "LLM_TIMEOUT",
            "TTS_ERROR",
            "TELEPHONY_DROP",
            "WEBHOOK_500",
            "HIGH_LATENCY"
    );

    private final VoiceGuardProperties properties;
    private final CallRecordRepository callRecordRepository;
    private final FailureRecordRepository failureRecordRepository;
    private final RcaReportRepository rcaReportRepository;
    private final FailureDetectionEngine failureDetectionEngine;
    private final RootCauseAnalyzer rootCauseAnalyzer;
    private final FailureService failureService;
    private final RcaService rcaService;
    private final CallStreamService callStreamService;

    public SampleDataGenerator(
            VoiceGuardProperties properties,
            CallRecordRepository callRecordRepository,
            FailureRecordRepository failureRecordRepository,
            RcaReportRepository rcaReportRepository,
            FailureDetectionEngine failureDetectionEngine,
            RootCauseAnalyzer rootCauseAnalyzer,
            FailureService failureService,
            RcaService rcaService,
            CallStreamService callStreamService) {
        this.properties = properties;
        this.callRecordRepository = callRecordRepository;
        this.failureRecordRepository = failureRecordRepository;
        this.rcaReportRepository = rcaReportRepository;
        this.failureDetectionEngine = failureDetectionEngine;
        this.rootCauseAnalyzer = rootCauseAnalyzer;
        this.failureService = failureService;
        this.rcaService = rcaService;
        this.callStreamService = callStreamService;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!properties.getSimulation().isAutoSeed()) {
            return;
        }
        if (callRecordRepository.count() > 0) {
            log.info("Database already contains call records; skipping automatic simulation seeding.");
            return;
        }
        int seedCount = properties.getSimulation().getSeedCount();
        SimulationResultResponse result = seedSimulatedData(seedCount);
        log.info("Auto-seeded {} simulated calls, {} events, {} webhooks, {} failures, and {} RCA reports.",
                result.getCallsGenerated(), result.getEventsGenerated(),
                result.getWebhooksGenerated(), result.getFailuresDetected(),
                result.getRcaReportsGenerated());
    }

    @Transactional
    public SimulationResultResponse seedSimulatedData(int count) {
        if (count < 1 || count > 5000) {
            throw new BadRequestException("Simulation count must be between 1 and 5000");
        }

        String batchPrefix = UUID.randomUUID().toString().substring(0, 6).toUpperCase(Locale.ROOT);
        Random random = new Random(System.nanoTime());
        LocalDateTime now = LocalDateTime.now();

        List<CallRecord> batchCalls = new ArrayList<>(count);
        int totalEvents = 0;
        int totalWebhooks = 0;

        for (int i = 1; i <= count; i++) {
            String callId = String.format("CALL-SIM-%s-%04d", batchPrefix, i);
            String agentId = AGENTS.get(random.nextInt(AGENTS.size()));
            String language = LANGUAGES.get(random.nextInt(LANGUAGES.size()));
            String customerRef = String.format("CUST-SYN-%04d", 1000 + random.nextInt(9000));

            int daysAgo = random.nextInt(14);
            int hour = 8 + random.nextInt(13);
            int minute = random.nextInt(60);
            LocalDateTime startTime = now.minusDays(daysAgo)
                    .withHour(hour).withMinute(minute).withSecond(random.nextInt(60)).withNano(0);

            int bucket = random.nextInt(100);
            CallRecord call = new CallRecord();
            call.setCallId(callId);
            call.setAgentId(agentId);
            call.setCustomerRef(customerRef);
            call.setLanguage(language);
            call.setCallStartTime(startTime);
            call.setSimulated(true);

            if (bucket < 64) {
                buildHealthyCall(call, startTime, random);
            } else if (bucket < 71) {
                buildHighLatencyCall(call, startTime, random);
            } else if (bucket < 78) {
                buildAsrFailureCall(call, startTime, random, i);
            } else if (bucket < 84) {
                buildLlmFailureCall(call, startTime, random);
            } else if (bucket < 89) {
                buildTtsFailureCall(call, startTime, random);
            } else if (bucket < 94) {
                buildTelephonyDropCall(call, startTime, random);
            } else {
                buildWebhookFailureCall(call, startTime, random);
            }

            totalEvents += call.getEvents().size();
            totalWebhooks += call.getWebhookLogs().size();
            batchCalls.add(call);
        }

        List<CallRecord> savedCalls = callRecordRepository.saveAll(batchCalls);

        List<FailureRecord> allFailures = new ArrayList<>();
        List<RcaReport> sampleRcas = new ArrayList<>();
        int rcaTarget = 12;

        for (CallRecord saved : savedCalls) {
            boolean needsEvaluation = saved.getCallStatus() != CallStatus.SUCCESS
                    || saved.getTotalLatencyMs() > properties.getThresholds().getHighLatencyMs()
                    || !saved.getWebhookLogs().isEmpty();
            if (!needsEvaluation) {
                continue;
            }
            List<FailureRecord> detected = failureDetectionEngine.evaluate(
                    saved, saved.getEvents(), saved.getWebhookLogs());
            allFailures.addAll(detected);

            if (!detected.isEmpty() && sampleRcas.size() < rcaTarget) {
                RcaReport report = rootCauseAnalyzer.analyze(saved, saved.getEvents(), saved.getWebhookLogs());
                int idx = sampleRcas.size();
                if (idx < 3) {
                    report.setResolutionStatus(RcaStatus.RESOLVED);
                    report.setHumanVerified(true);
                    report.setVerifiedRootCause("Analyst verified: " + report.getSuspectedRootCause());
                    report.setVerificationResults("Confirmed via chronological event trace and post-fix replay.");

                    InvestigationNote note = new InvestigationNote();
                    note.setAuthor("senior.analyst@voiceguard.local");
                    note.setNoteContent("Verified chronological timeline and confirmed primary fault component.");
                    note.setVerificationNote(true);
                    report.addNote(note);

                    for (FailureRecord f : detected) {
                        f.setInvestigationStatus(RcaStatus.RESOLVED);
                    }
                } else if (idx < 6) {
                    report.setResolutionStatus(RcaStatus.UNDER_INVESTIGATION);
                    for (FailureRecord f : detected) {
                        f.setInvestigationStatus(RcaStatus.UNDER_INVESTIGATION);
                    }
                } else if (idx < 9) {
                    report.setResolutionStatus(RcaStatus.OPEN);
                }
                sampleRcas.add(report);
            }
        }

        if (!allFailures.isEmpty()) {
            failureRecordRepository.saveAll(allFailures);
        }
        if (!sampleRcas.isEmpty()) {
            rcaReportRepository.saveAll(sampleRcas);
        }

        // Broadcast a capped sample of recently seeded events to any active live stream viewers
        if (callStreamService.getActiveClientCount() > 0 && !savedCalls.isEmpty()) {
            int startIdx = Math.max(0, savedCalls.size() - 3);
            for (int idx = startIdx; idx < savedCalls.size(); idx++) {
                savedCalls.get(idx).getEvents().stream()
                        .map(DtoMapper::toEventResponse)
                        .forEach(callStreamService::broadcastEvent);
            }
        }

        SimulationResultResponse response = new SimulationResultResponse();
        response.setScenario("BATCH_SEED");
        response.setMessage("Generated " + savedCalls.size() + " simulated call records with consistent timelines.");
        response.setCallsGenerated(savedCalls.size());
        response.setEventsGenerated(totalEvents);
        response.setWebhooksGenerated(totalWebhooks);
        response.setFailuresDetected(allFailures.size());
        response.setRcaReportsGenerated(sampleRcas.size());
        return response;
    }

    @Transactional
    public SimulationResultResponse injectFailureScenario(SimulateFailureRequest request) {
        String scenario = request.getScenario().trim().toUpperCase(Locale.ROOT);
        if (!SUPPORTED_SCENARIOS.contains(scenario)) {
            throw new BadRequestException("Unsupported scenario '" + scenario
                    + "'. Supported scenarios: " + String.join(", ", SUPPORTED_SCENARIOS));
        }

        Random random = new Random(System.nanoTime());
        LocalDateTime startTime = LocalDateTime.now().minusMinutes(2).withNano(0);
        String callId = "CALL-SIM-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT);

        CallRecord call = new CallRecord();
        call.setCallId(callId);
        call.setAgentId(request.getAgentId() != null && !request.getAgentId().isBlank()
                ? request.getAgentId().trim() : "AGENT-FLIGHT-01");
        call.setCustomerRef(String.format("CUST-SYN-%04d", 1000 + random.nextInt(9000)));
        call.setLanguage(request.getLanguage() != null && !request.getLanguage().isBlank()
                ? request.getLanguage().trim() : "en-IN");
        call.setCallStartTime(startTime);
        call.setSimulated(true);

        switch (scenario) {
            case "ASR_MISMATCH" -> buildAsrFailureCall(call, startTime, random, 0);
            case "LLM_TIMEOUT" -> buildLlmFailureCall(call, startTime, random);
            case "TTS_ERROR" -> buildTtsFailureCall(call, startTime, random);
            case "TELEPHONY_DROP" -> buildTelephonyDropCall(call, startTime, random);
            case "WEBHOOK_500" -> buildWebhookFailureCall(call, startTime, random);
            case "HIGH_LATENCY" -> buildHighLatencyCall(call, startTime, random);
            default -> throw new BadRequestException("Unsupported scenario: " + scenario);
        }

        CallRecord saved = callRecordRepository.save(call);

        List<FailureResponse> detectedFailures = List.of();
        if (request.isAutoRunDetection()) {
            detectedFailures = failureService.detectFailuresForCall(saved.getCallId());
        }

        RcaReportResponse rcaReport = null;
        if (request.isAutoGenerateRca()) {
            rcaReport = rcaService.analyzeCall(saved.getCallId());
        }

        List<CallEventResponse> eventResponses = saved.getEvents().stream()
                .map(DtoMapper::toEventResponse)
                .toList();
        
        // Broadcast events, failure alerts, and RCA hypotheses to live stream
        eventResponses.forEach(callStreamService::broadcastEvent);
        detectedFailures.forEach(callStreamService::broadcastFailure);
        if (rcaReport != null) {
            callStreamService.broadcastRca(rcaReport);
        }

        SimulationResultResponse result = new SimulationResultResponse();
        result.setScenario(scenario);
        result.setMessage("Injected simulated scenario " + scenario + " for call " + saved.getCallId());
        result.setCallsGenerated(1);
        result.setEventsGenerated(saved.getEvents().size());
        result.setWebhooksGenerated(saved.getWebhookLogs().size());
        result.setFailuresDetected(detectedFailures.size());
        result.setRcaReportsGenerated(rcaReport != null ? 1 : 0);
        result.setInjectedCall(DtoMapper.toCallResponse(saved));
        result.setInjectedEvents(eventResponses);
        result.setDetectedFailures(detectedFailures);
        result.setGeneratedRcaReport(rcaReport);
        return result;
    }

    private void buildHealthyCall(CallRecord call, LocalDateTime start, Random random) {
        long asrMs = 180 + random.nextInt(220);
        long llmMs = 280 + random.nextInt(320);
        long ttsMs = 140 + random.nextInt(180);
        long telMs = 45 + random.nextInt(40);
        int duration = 45 + random.nextInt(180);

        call.setCallStatus(CallStatus.SUCCESS);
        call.setDurationSeconds(duration);
        call.setTotalLatencyMs(asrMs + llmMs + ttsMs);
        call.setCallCost(calcCost(duration));
        call.setCallEndTime(start.plusSeconds(duration));
        call.setReferenceTranscript("I would like to check my upcoming reservation status.");
        call.setAsrTranscript("I would like to check my upcoming reservation status.");
        call.setLlmResponse("Your reservation is confirmed and scheduled on time.");

        call.addEvent(createEvent("ASR", ComponentType.ASR, "TRANSCRIPTION_COMPLETED",
                EventStatus.SUCCESS, asrMs, null, null, start.plusSeconds(1)));
        call.addEvent(createEvent("LLM", ComponentType.LLM, "RESPONSE_GENERATED",
                EventStatus.SUCCESS, llmMs, null, null, start.plusSeconds(3)));
        call.addEvent(createEvent("TTS", ComponentType.TTS, "AUDIO_SYNTHESIZED",
                EventStatus.SUCCESS, ttsMs, null, null, start.plusSeconds(5)));
        call.addEvent(createEvent("TELEPHONY", ComponentType.TELEPHONY, "CALL_COMPLETED",
                EventStatus.SUCCESS, telMs, null, null, start.plusSeconds(duration)));

        if (random.nextInt(10) < 7) {
            WebhookLog wh = createWebhook(call.getCallId(),
                    WEBHOOK_ENDPOINTS.get(random.nextInt(WEBHOOK_ENDPOINTS.size())),
                    "POST", "idem-" + call.getCallId(),
                    200, WebhookDeliveryStatus.SUCCESS, 0,
                    start.plusSeconds(duration + 1L), null);
            call.addWebhookLog(wh);
            call.addEvent(createEvent("WEBHOOK", ComponentType.WEBHOOK, "WEBHOOK_DELIVERED",
                    EventStatus.SUCCESS, 95L, null, null, start.plusSeconds(duration + 1L)));
        }
    }

    private void buildHighLatencyCall(CallRecord call, LocalDateTime start, Random random) {
        long asrMs = 420 + random.nextInt(200);
        long llmMs = 1450 + random.nextInt(900);
        long ttsMs = 340 + random.nextInt(220);
        int duration = 70 + random.nextInt(120);

        call.setCallStatus(CallStatus.SUCCESS);
        call.setDurationSeconds(duration);
        call.setTotalLatencyMs(asrMs + llmMs + ttsMs);
        call.setCallCost(calcCost(duration));
        call.setCallEndTime(start.plusSeconds(duration));
        call.setFailureReason("Total conversational latency exceeded SLA threshold");
        call.setReferenceTranscript("What is my account balance for this month?");
        call.setAsrTranscript("What is my account balance for this month?");
        call.setLlmResponse("Your current monthly balance is verified and up to date.");

        call.addEvent(createEvent("ASR", ComponentType.ASR, "TRANSCRIPTION_COMPLETED",
                EventStatus.SUCCESS, asrMs, null, null, start.plusSeconds(1)));
        call.addEvent(createEvent("LLM", ComponentType.LLM, "RESPONSE_GENERATED",
                EventStatus.WARNING, llmMs, "LATENCY_SPIKE", "LLM inference took " + llmMs + "ms", start.plusSeconds(4)));
        call.addEvent(createEvent("TTS", ComponentType.TTS, "AUDIO_SYNTHESIZED",
                EventStatus.SUCCESS, ttsMs, null, null, start.plusSeconds(6)));
        call.addEvent(createEvent("TELEPHONY", ComponentType.TELEPHONY, "CALL_COMPLETED",
                EventStatus.SUCCESS, 55L, null, null, start.plusSeconds(duration)));
    }

    private void buildAsrFailureCall(CallRecord call, LocalDateTime start, Random random, int index) {
        long asrMs = 480 + random.nextInt(250);
        long llmMs = 360 + random.nextInt(150);
        long ttsMs = 210 + random.nextInt(100);
        int duration = 35 + random.nextInt(70);

        boolean useFlightExample = (index % 2 == 0);
        String ref = useFlightExample
                ? "I want to cancel my flight."
                : "Please refund my cancelled subscription.";
        String asr = useFlightExample
                ? "I want to book my flight."
                : "Please renew my annual subscription.";
        String llm = useFlightExample
                ? "Your flight booking is confirmed."
                : "Your annual subscription renewal is processed.";

        call.setCallStatus(CallStatus.FAILED);
        call.setDurationSeconds(duration);
        call.setTotalLatencyMs(asrMs + llmMs + ttsMs);
        call.setCallCost(calcCost(duration));
        call.setCallEndTime(start.plusSeconds(duration));
        call.setFailureReason("ASR transcription diverged from caller intent");
        call.setReferenceTranscript(ref);
        call.setAsrTranscript(asr);
        call.setLlmResponse(llm);

        call.addEvent(createEvent("ASR", ComponentType.ASR, "TRANSCRIPTION_MISMATCH",
                EventStatus.WARNING, asrMs, "ASR_LOW_CONFIDENCE_MISMATCH",
                "Low acoustic confidence (0.41) due to background noise on " + call.getLanguage(),
                start.plusSeconds(1)));
        call.addEvent(createEvent("LLM", ComponentType.LLM, "RESPONSE_GENERATED",
                EventStatus.SUCCESS, llmMs, null, null, start.plusSeconds(3)));
        call.addEvent(createEvent("TTS", ComponentType.TTS, "AUDIO_SYNTHESIZED",
                EventStatus.SUCCESS, ttsMs, null, null, start.plusSeconds(5)));
        call.addEvent(createEvent("TELEPHONY", ComponentType.TELEPHONY, "CALL_COMPLETED",
                EventStatus.SUCCESS, 40L, null, null, start.plusSeconds(duration)));
    }

    private void buildLlmFailureCall(CallRecord call, LocalDateTime start, Random random) {
        long asrMs = 250 + random.nextInt(120);
        long llmMs = 2100 + random.nextInt(800);
        int duration = 20 + random.nextInt(30);

        call.setCallStatus(CallStatus.FAILED);
        call.setDurationSeconds(duration);
        call.setTotalLatencyMs(asrMs + llmMs);
        call.setCallCost(calcCost(duration));
        call.setCallEndTime(start.plusSeconds(duration));
        call.setFailureReason("LLM gateway timed out waiting for completion");
        call.setReferenceTranscript("Can you reschedule my appointment to tomorrow morning?");
        call.setAsrTranscript("Can you reschedule my appointment to tomorrow morning?");

        call.addEvent(createEvent("ASR", ComponentType.ASR, "TRANSCRIPTION_COMPLETED",
                EventStatus.SUCCESS, asrMs, null, null, start.plusSeconds(1)));
        call.addEvent(createEvent("LLM", ComponentType.LLM, "INFERENCE_TIMEOUT",
                EventStatus.TIMEOUT, llmMs, "LLM_GATEWAY_TIMEOUT",
                "Upstream LLM inference timed out after " + llmMs + "ms", start.plusSeconds(4)));
        call.addEvent(createEvent("TTS", ComponentType.TTS, "SYNTHESIS_ABORTED",
                EventStatus.ERROR, 15L, "TTS_SKIPPED_UPSTREAM_TIMEOUT",
                "No LLM text payload available for TTS synthesis", start.plusSeconds(5)));
    }

    private void buildTtsFailureCall(CallRecord call, LocalDateTime start, Random random) {
        long asrMs = 210 + random.nextInt(100);
        long llmMs = 340 + random.nextInt(160);
        long ttsMs = 950 + random.nextInt(300);
        int duration = 25 + random.nextInt(40);

        call.setCallStatus(CallStatus.FAILED);
        call.setDurationSeconds(duration);
        call.setTotalLatencyMs(asrMs + llmMs + ttsMs);
        call.setCallCost(calcCost(duration));
        call.setCallEndTime(start.plusSeconds(duration));
        call.setFailureReason("TTS synthesis engine returned HTTP 503");
        call.setReferenceTranscript("Tell me my delivery ETA.");
        call.setAsrTranscript("Tell me my delivery ETA.");
        call.setLlmResponse("Your package is out for delivery today.");

        call.addEvent(createEvent("ASR", ComponentType.ASR, "TRANSCRIPTION_COMPLETED",
                EventStatus.SUCCESS, asrMs, null, null, start.plusSeconds(1)));
        call.addEvent(createEvent("LLM", ComponentType.LLM, "RESPONSE_GENERATED",
                EventStatus.SUCCESS, llmMs, null, null, start.plusSeconds(3)));
        call.addEvent(createEvent("TTS", ComponentType.TTS, "SYNTHESIS_FAILED",
                EventStatus.ERROR, ttsMs, "TTS_SYNTH_503",
                "Neural voice synthesizer unavailable for language " + call.getLanguage(), start.plusSeconds(5)));
    }

    private void buildTelephonyDropCall(CallRecord call, LocalDateTime start, Random random) {
        long asrMs = 230 + random.nextInt(110);
        long llmMs = 310 + random.nextInt(140);
        int duration = 15 + random.nextInt(25);

        call.setCallStatus(CallStatus.DROPPED);
        call.setDurationSeconds(duration);
        call.setTotalLatencyMs(asrMs + llmMs + 420L);
        call.setCallCost(calcCost(duration));
        call.setCallEndTime(start.plusSeconds(duration));
        call.setFailureReason("SIP trunk disconnected unexpectedly (RTP timeout)");
        call.setReferenceTranscript("Hello, I need help updating my billing address.");
        call.setAsrTranscript("Hello, I need help updating my billing address.");

        call.addEvent(createEvent("ASR", ComponentType.ASR, "TRANSCRIPTION_COMPLETED",
                EventStatus.SUCCESS, asrMs, null, null, start.plusSeconds(1)));
        call.addEvent(createEvent("LLM", ComponentType.LLM, "RESPONSE_GENERATED",
                EventStatus.SUCCESS, llmMs, null, null, start.plusSeconds(3)));
        call.addEvent(createEvent("TELEPHONY", ComponentType.TELEPHONY, "SIP_DISCONNECT",
                EventStatus.ERROR, 420L, "SIP_BYE_UNEXPECTED",
                "Carrier SIP session dropped due to RTP media timeout", start.plusSeconds(duration)));
    }

    private void buildWebhookFailureCall(CallRecord call, LocalDateTime start, Random random) {
        long asrMs = 200 + random.nextInt(120);
        long llmMs = 310 + random.nextInt(150);
        long ttsMs = 170 + random.nextInt(100);
        int duration = 50 + random.nextInt(90);

        call.setCallStatus(CallStatus.SUCCESS);
        call.setDurationSeconds(duration);
        call.setTotalLatencyMs(asrMs + llmMs + ttsMs);
        call.setCallCost(calcCost(duration));
        call.setCallEndTime(start.plusSeconds(duration));
        call.setReferenceTranscript("Confirm my support ticket number.");
        call.setAsrTranscript("Confirm my support ticket number.");
        call.setLlmResponse("Your support ticket has been logged.");

        call.addEvent(createEvent("ASR", ComponentType.ASR, "TRANSCRIPTION_COMPLETED",
                EventStatus.SUCCESS, asrMs, null, null, start.plusSeconds(1)));
        call.addEvent(createEvent("LLM", ComponentType.LLM, "RESPONSE_GENERATED",
                EventStatus.SUCCESS, llmMs, null, null, start.plusSeconds(3)));
        call.addEvent(createEvent("TTS", ComponentType.TTS, "AUDIO_SYNTHESIZED",
                EventStatus.SUCCESS, ttsMs, null, null, start.plusSeconds(5)));
        call.addEvent(createEvent("TELEPHONY", ComponentType.TELEPHONY, "CALL_COMPLETED",
                EventStatus.SUCCESS, 45L, null, null, start.plusSeconds(duration)));

        int[] codes = {500, 404, 401, 400, 0};
        int code = codes[random.nextInt(codes.length)];
        WebhookDeliveryStatus whStatus = (code == 0) ? WebhookDeliveryStatus.TIMEOUT : WebhookDeliveryStatus.FAILED;
        Integer httpCode = (code == 0) ? null : code;
        String errDetail = switch (code) {
            case 500 -> "Downstream CRM returned 500 Internal Server Error";
            case 404 -> "Destination webhook endpoint not found (404)";
            case 401 -> "Webhook signature / bearer token rejected (401)";
            case 400 -> "Payload schema validation failed at receiver (400)";
            default -> "Socket read timeout after 5000ms waiting for webhook receiver";
        };
        int retries = (code == 500 || code == 0) ? 2 + random.nextInt(2) : 0;
        String idemKey = (code == 500 || code == 0) ? "idem-" + call.getCallId() : null;
        String endpoint = WEBHOOK_ENDPOINTS.get(random.nextInt(WEBHOOK_ENDPOINTS.size()));

        WebhookLog wh = createWebhook(call.getCallId(), endpoint, "POST", idemKey,
                httpCode, whStatus, retries, start.plusSeconds(duration + 1L), errDetail);
        call.addWebhookLog(wh);
        call.addEvent(createEvent("WEBHOOK", ComponentType.WEBHOOK, "WEBHOOK_DELIVERY_FAILED",
                code == 0 ? EventStatus.TIMEOUT : EventStatus.ERROR,
                code == 0 ? 5000L : 420L,
                code == 0 ? "WEBHOOK_TIMEOUT" : "HTTP_" + code,
                errDetail, start.plusSeconds(duration + 1L)));
    }

    private CallEvent createEvent(
            String prefix,
            ComponentType component,
            String eventType,
            EventStatus status,
            Long latencyMs,
            String errorCode,
            String errorMessage,
            LocalDateTime timestamp) {
        CallEvent event = new CallEvent();
        event.setEventId("EVT-" + prefix + "-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT));
        event.setComponent(component);
        event.setEventType(eventType);
        event.setEventStatus(status);
        event.setLatencyMs(latencyMs);
        event.setErrorCode(errorCode);
        event.setErrorMessage(errorMessage);
        event.setEventTimestamp(timestamp);
        return event;
    }

    private WebhookLog createWebhook(
            String callId,
            String endpoint,
            String method,
            String idempotencyKey,
            Integer httpStatusCode,
            WebhookDeliveryStatus status,
            int retries,
            LocalDateTime requestTime,
            String errorDetails) {
        WebhookLog wh = new WebhookLog();
        wh.setWebhookId("WH-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT));
        wh.setDestinationEndpoint(endpoint);
        wh.setHttpMethod(method);
        wh.setIdempotencyKey(idempotencyKey);
        wh.setHttpStatusCode(httpStatusCode);
        wh.setDeliveryStatus(status);
        wh.setRetryCount(retries);
        wh.setRequestTimestamp(requestTime);
        wh.setResponseTimestamp(requestTime.plusSeconds(1));
        wh.setErrorDetails(errorDetails);
        return wh;
    }

    private BigDecimal calcCost(int durationSeconds) {
        return BigDecimal.valueOf(durationSeconds * 0.00085).setScale(4, RoundingMode.HALF_UP);
    }
}
