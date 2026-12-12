package com.quickvaani.controller;

import com.quickvaani.model.*;
import com.quickvaani.repository.*;
import com.quickvaani.service.AiIntelligenceService;
import com.quickvaani.service.CodCollectionsService;
import com.quickvaani.service.SupportedLanguage;
import com.quickvaani.service.TranslationService;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;

@RestController
@RequestMapping("/api/calls")
public class CallController {

    private final CallSessionRepository callSessionRepository;
    private final CallTranscriptRepository callTranscriptRepository;
    private final DeliveryOrderRepository orderRepository;
    private final UserRepository userRepository;
    private final TranslationService translationService;
    private final AiIntelligenceService aiIntelligenceService;
    private final CodCollectionsService codCollectionsService;
    private final SimpMessagingTemplate messagingTemplate;

    public CallController(CallSessionRepository callSessionRepository,
                          CallTranscriptRepository callTranscriptRepository,
                          DeliveryOrderRepository orderRepository,
                          UserRepository userRepository,
                          TranslationService translationService,
                          AiIntelligenceService aiIntelligenceService,
                          CodCollectionsService codCollectionsService,
                          SimpMessagingTemplate messagingTemplate) {
        this.callSessionRepository = callSessionRepository;
        this.callTranscriptRepository = callTranscriptRepository;
        this.orderRepository = orderRepository;
        this.userRepository = userRepository;
        this.translationService = translationService;
        this.aiIntelligenceService = aiIntelligenceService;
        this.codCollectionsService = codCollectionsService;
        this.messagingTemplate = messagingTemplate;
    }

    @GetMapping
    public List<Map<String, Object>> listCalls(@RequestParam(required = false) Long orderId) {
        List<CallSession> sessions = orderId != null
                ? callSessionRepository.findByOrderIdOrderByStartedAtDesc(orderId)
                : callSessionRepository.findAllByOrderByStartedAtDesc();

        Map<Long, DeliveryOrder> orders = new HashMap<>();
        orderRepository.findAll().forEach(o -> orders.put(o.getId(), o));
        Map<Long, User> users = new HashMap<>();
        userRepository.findAll().forEach(u -> users.put(u.getId(), u));

        List<Map<String, Object>> list = new ArrayList<>();
        for (CallSession s : sessions) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("session", s);
            item.put("order", orders.get(s.getOrderId()));
            item.put("customer", users.get(s.getCustomerId()));
            item.put("partner", users.get(s.getPartnerId()));
            item.put("transcriptCount", callTranscriptRepository.findByCallSessionIdOrderByCreatedAtAsc(s.getId()).size());
            list.add(item);
        }
        return list;
    }

    @GetMapping("/{sessionCode}/transcripts")
    public List<CallTranscript> getTranscripts(@PathVariable String sessionCode) {
        CallSession session = callSessionRepository.findBySessionCode(sessionCode)
                .orElseThrow(() -> new IllegalArgumentException("Call session not found: " + sessionCode));
        return callTranscriptRepository.findByCallSessionIdOrderByCreatedAtAsc(session.getId());
    }

    @PostMapping("/start")
    public CallSession startCall(@RequestBody Map<String, Object> body) {
        Long orderId = Long.valueOf(String.valueOf(body.get("orderId")));
        DeliveryOrder order = orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Order not found: " + orderId));

        User customer = userRepository.findById(order.getCustomerId()).orElse(null);
        User partner = userRepository.findById(order.getPartnerId()).orElse(null);

        String customerLang = SupportedLanguage.normalizeCode(
                String.valueOf(body.getOrDefault("customerLanguage",
                        customer != null ? customer.getPreferredLanguage() : "ta-IN")));
        String partnerLang = SupportedLanguage.normalizeCode(
                String.valueOf(body.getOrDefault("partnerLanguage",
                        partner != null ? partner.getPreferredLanguage() : "hi-IN")));
        boolean autoDetect = Boolean.parseBoolean(String.valueOf(body.getOrDefault("autoDetectEnabled", true)));

        CallSession session = new CallSession();
        session.setSessionCode("CALL-" + order.getOrderCode() + "-" + (System.currentTimeMillis() % 10000));
        session.setOrderId(order.getId());
        session.setCustomerId(order.getCustomerId());
        session.setPartnerId(order.getPartnerId());
        session.setCustomerLanguage(customerLang);
        session.setPartnerLanguage(partnerLang);
        session.setAutoDetectEnabled(autoDetect);
        session.setStatus("ACTIVE");
        session.setStartedAt(LocalDateTime.now());

        CallSession saved = callSessionRepository.save(session);
        messagingTemplate.convertAndSend("/topic/orders/" + order.getId() + "/call-events", Map.of(
                "type", "CALL_STARTED",
                "session", saved
        ));
        return saved;
    }

    @PostMapping("/{sessionCode}/utterance")
    public Map<String, Object> processUtterance(@PathVariable String sessionCode, @RequestBody Map<String, Object> body) {
        CallSession session = callSessionRepository.findBySessionCode(sessionCode)
                .orElseThrow(() -> new IllegalArgumentException("Call session not found: " + sessionCode));
        DeliveryOrder order = orderRepository.findById(session.getOrderId())
                .orElseThrow(() -> new IllegalArgumentException("Order not found"));

        String speakerRole = String.valueOf(body.getOrDefault("speakerRole", "CUSTOMER")).toUpperCase();
        String speakerName = String.valueOf(body.getOrDefault("speakerName",
                "CUSTOMER".equals(speakerRole) ? "Customer" : "Delivery Partner"));
        String text = String.valueOf(body.getOrDefault("text", "")).trim();
        boolean autoDetect = body.containsKey("autoDetect")
                ? Boolean.parseBoolean(String.valueOf(body.get("autoDetect")))
                : Boolean.TRUE.equals(session.getAutoDetectEnabled());

        String expectedSource = "CUSTOMER".equals(speakerRole)
                ? session.getCustomerLanguage()
                : session.getPartnerLanguage();
        String targetLang = "CUSTOMER".equals(speakerRole)
                ? session.getPartnerLanguage()
                : session.getCustomerLanguage();

        if (body.get("sourceLanguage") != null && !String.valueOf(body.get("sourceLanguage")).isBlank()) {
            expectedSource = SupportedLanguage.normalizeCode(String.valueOf(body.get("sourceLanguage")));
        }
        if (body.get("targetLanguage") != null && !String.valueOf(body.get("targetLanguage")).isBlank()) {
            targetLang = SupportedLanguage.normalizeCode(String.valueOf(body.get("targetLanguage")));
        }

        TranslationService.TranslationResult tr = translationService.translate(text, expectedSource, targetLang, autoDetect);
        AiIntelligenceService.UtteranceAnalysis analysis = aiIntelligenceService.analyzeUtterance(tr.originalText(), tr.englishGloss());

        CallTranscript transcript = new CallTranscript();
        transcript.setCallSessionId(session.getId());
        transcript.setSpeakerRole(speakerRole);
        transcript.setSpeakerName(speakerName);
        transcript.setDetectedLanguage(tr.detectedSourceLanguage());
        transcript.setOriginalText(tr.originalText());
        transcript.setTargetLanguage(tr.targetLanguage());
        transcript.setTranslatedText(tr.translatedText());
        transcript.setEnglishGloss(tr.englishGloss());
        transcript.setSentimentScore(analysis.sentimentScore());
        transcript.setTriggerTags(String.join(", ", analysis.triggerTags()));
        transcript.setCreatedAt(LocalDateTime.now());
        CallTranscript savedTranscript = callTranscriptRepository.save(transcript);

        // Update session rolling sentiment & risk
        List<CallTranscript> allTurns = callTranscriptRepository.findByCallSessionIdOrderByCreatedAtAsc(session.getId());
        double avg = allTurns.stream().mapToDouble(t -> t.getSentimentScore() == null ? 0.0 : t.getSentimentScore()).average().orElse(0.0);
        session.setAvgSentiment(Math.round(avg * 100.0) / 100.0);
        if (analysis.escalationTriggered()) {
            session.setRiskLevel("HIGH");
            session.setStatus("ESCALATED");
        } else if ("MEDIUM".equals(analysis.riskLevel()) && !"HIGH".equals(session.getRiskLevel())) {
            session.setRiskLevel("MEDIUM");
        }
        callSessionRepository.save(session);

        // Reference Test Case 1: Escalation Monitoring
        EscalationAlert escalationAlert = null;
        if (analysis.escalationTriggered()) {
            String custName = userRepository.findById(order.getCustomerId()).map(User::getName).orElse(speakerName);
            escalationAlert = aiIntelligenceService.createEscalationAlert(
                    order, session, custName, tr.detectedSourceLanguage(),
                    tr.originalText(), tr.englishGloss(), analysis
            );
        }

        // Reference Test Case 2: Collections / COD Compliance Guardrails
        CodCollection codUpdate = null;
        if ("COD".equalsIgnoreCase(order.getPaymentMode())) {
            codUpdate = codCollectionsService.evaluateUtteranceForGuardrails(order.getId(), speakerRole, tr.englishGloss());
        }

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("transcript", savedTranscript);
        payload.put("providerUsed", tr.providerUsed());
        payload.put("analysis", analysis);
        payload.put("session", session);
        if (escalationAlert != null) payload.put("escalationAlert", escalationAlert);
        if (codUpdate != null) payload.put("codCollection", codUpdate);

        messagingTemplate.convertAndSend("/topic/calls/" + sessionCode + "/subtitles", payload);
        return payload;
    }

    @PatchMapping("/{sessionCode}/languages")
    public CallSession updateCallLanguages(@PathVariable String sessionCode, @RequestBody Map<String, Object> body) {
        CallSession session = callSessionRepository.findBySessionCode(sessionCode)
                .orElseThrow(() -> new IllegalArgumentException("Call session not found: " + sessionCode));
        if (body.containsKey("customerLanguage")) {
            session.setCustomerLanguage(SupportedLanguage.normalizeCode(String.valueOf(body.get("customerLanguage"))));
        }
        if (body.containsKey("partnerLanguage")) {
            session.setPartnerLanguage(SupportedLanguage.normalizeCode(String.valueOf(body.get("partnerLanguage"))));
        }
        if (body.containsKey("autoDetectEnabled")) {
            session.setAutoDetectEnabled(Boolean.parseBoolean(String.valueOf(body.get("autoDetectEnabled"))));
        }
        CallSession saved = callSessionRepository.save(session);
        messagingTemplate.convertAndSend("/topic/calls/" + sessionCode + "/events", Map.of(
                "type", "LANGUAGES_UPDATED",
                "session", saved
        ));
        return saved;
    }

    @PostMapping("/{sessionCode}/end")
    public Map<String, Object> endCall(@PathVariable String sessionCode) {
        CallSession session = callSessionRepository.findBySessionCode(sessionCode)
                .orElseThrow(() -> new IllegalArgumentException("Call session not found: " + sessionCode));
        DeliveryOrder order = orderRepository.findById(session.getOrderId())
                .orElseThrow(() -> new IllegalArgumentException("Order not found"));

        List<CallTranscript> transcripts = callTranscriptRepository.findByCallSessionIdOrderByCreatedAtAsc(session.getId());
        session.setEndedAt(LocalDateTime.now());
        long secs = Math.max(12, Duration.between(session.getStartedAt(), session.getEndedAt()).getSeconds());
        session.setDurationSeconds((int) secs);
        if (!"ESCALATED".equals(session.getStatus())) {
            session.setStatus("ENDED");
        }

        String summary = aiIntelligenceService.generateCallSummary(order, session, transcripts);
        session.setAiSummary(summary);
        if ("HIGH".equals(session.getRiskLevel())) {
            session.setOutcomeTag("Escalated");
        } else if ("PAID".equalsIgnoreCase(order.getCodStatus())) {
            session.setOutcomeTag("COD Paid");
        } else {
            session.setOutcomeTag("Resolved");
        }

        CallSession saved = callSessionRepository.save(session);
        messagingTemplate.convertAndSend("/topic/calls/" + sessionCode + "/events", Map.of(
                "type", "CALL_ENDED",
                "session", saved
        ));
        return Map.of("session", saved, "transcripts", transcripts);
    }
}
