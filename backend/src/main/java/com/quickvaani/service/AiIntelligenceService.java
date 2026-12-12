package com.quickvaani.service;

import com.quickvaani.model.CallSession;
import com.quickvaani.model.CallTranscript;
import com.quickvaani.model.DeliveryOrder;
import com.quickvaani.model.EscalationAlert;
import com.quickvaani.repository.EscalationAlertRepository;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;

/**
 * ConvoZen Reference Test Case 1: Escalation Monitoring + Real-time Sentiment & AI Call Summaries.
 * Reference: https://convozen.ai/use-cases/escalation-monitoring
 */
@Service
public class AiIntelligenceService {

    private final EscalationAlertRepository escalationAlertRepository;
    private final SimpMessagingTemplate messagingTemplate;

    public AiIntelligenceService(EscalationAlertRepository escalationAlertRepository,
                                 SimpMessagingTemplate messagingTemplate) {
        this.escalationAlertRepository = escalationAlertRepository;
        this.messagingTemplate = messagingTemplate;
    }

    public record UtteranceAnalysis(
            double sentimentScore,
            List<String> triggerTags,
            String riskLevel,
            boolean escalationTriggered,
            String nextBestAction
    ) {}

    public UtteranceAnalysis analyzeUtterance(String originalText, String englishGloss) {
        String combined = ((originalText == null ? "" : originalText) + " " + (englishGloss == null ? "" : englishGloss))
                .toLowerCase(Locale.ROOT);

        double score = 0.15;
        List<String> triggers = new ArrayList<>();

        // Positive cues
        if (containsAny(combined, "thank", "thanks", "great", "good", "okay", "ok", "paid", "namaste", "vanakkam", "namaskaram", "safely", "appreciate", "please")) {
            score += 0.35;
        }
        // Negative / Escalation triggers (ConvoZen Escalation Monitoring)
        if (containsAny(combined, "late", "delay", "delayed", "waiting so long", "romba late", "bahut der", "slow")) {
            score -= 0.45;
            triggers.add("Late Delivery Frustration");
        }
        if (containsAny(combined, "refund", "money back", "return my money", "ரீஃபண்ட்", "रिफंड", "రిఫండ్", "ರೀಫಂಡ್")) {
            score -= 0.55;
            triggers.add("Refund Demand");
        }
        if (containsAny(combined, "cancel", "don't want", "dont want", "कैंसल", "கேன்சல்", "క్యాన్సిల్")) {
            score -= 0.45;
            triggers.add("Cancellation Intent");
        }
        if (containsAny(combined, "missing", "damaged", "spoiled", "rotten", "wrong item", "broken", "leak")) {
            score -= 0.50;
            triggers.add("Item Quality / Missing Issue");
        }
        if (containsAny(combined, "consumer court", "twitter", "social media", "police", "legal", "complaint", "fraud", "cheat", "worst", "useless", "rude", "angry")) {
            score -= 0.70;
            triggers.add("Legal / Social Media Escalation Risk");
        }
        if (containsAny(combined, "overcharg", "wrong amount", "already paid", "extra money", "dispute")) {
            score -= 0.45;
            triggers.add("COD Billing Dispute");
        }

        score = Math.max(-1.0, Math.min(1.0, Math.round(score * 100.0) / 100.0));

        String risk = "LOW";
        if (score <= -0.50 || triggers.size() >= 2) {
            risk = "HIGH";
        } else if (score <= -0.20 || triggers.size() == 1) {
            risk = "MEDIUM";
        }

        boolean escalate = "HIGH".equals(risk);
        String nextBestAction = buildNextBestAction(triggers);

        return new UtteranceAnalysis(score, triggers, risk, escalate, nextBestAction);
    }

    public EscalationAlert createEscalationAlert(DeliveryOrder order,
                                                 CallSession session,
                                                 String customerName,
                                                 String detectedLang,
                                                 String originalText,
                                                 String englishGloss,
                                                 UtteranceAnalysis analysis) {
        EscalationAlert alert = new EscalationAlert();
        alert.setOrderId(order.getId());
        alert.setCallSessionId(session != null ? session.getId() : null);
        alert.setOrderCode(order.getOrderCode());
        alert.setCustomerName(customerName);
        alert.setDetectedLanguage(detectedLang);
        alert.setTriggerType(String.join(" + ", analysis.triggerTags().isEmpty()
                ? List.of("Negative Sentiment Drop")
                : analysis.triggerTags()));
        alert.setSeverity(analysis.sentimentScore() <= -0.7 ? "CRITICAL" : "HIGH");
        alert.setSentimentScore(analysis.sentimentScore());
        alert.setUtteranceExcerpt(originalText);
        alert.setEnglishExcerpt(englishGloss);
        alert.setContextSummary("Order " + order.getOrderCode() + " (" + order.getStatus() + ", ETA "
                + order.getEtaMinutes() + " min, " + order.getPaymentMode() + "). Customer spoke in "
                + SupportedLanguage.label(detectedLang) + " with sentiment score " + analysis.sentimentScore() + ".");
        alert.setNextBestAction(analysis.nextBestAction());
        alert.setHandoffStatus("OPEN");
        alert.setCreatedAt(LocalDateTime.now());

        EscalationAlert saved = escalationAlertRepository.save(alert);
        messagingTemplate.convertAndSend("/topic/ops/escalations", saved);
        return saved;
    }

    public String generateCallSummary(DeliveryOrder order, CallSession session, List<CallTranscript> transcripts) {
        String langPair = SupportedLanguage.label(session.getCustomerLanguage()) + " ⇄ "
                + SupportedLanguage.label(session.getPartnerLanguage());
        if (transcripts == null || transcripts.isEmpty()) {
            return "• Connected multilingual call (" + langPair + ") for order " + order.getOrderCode() + ".\n"
                    + "• No spoken turns were logged before call ended.";
        }

        List<String> bullets = new ArrayList<>();
        bullets.add("Multilingual bridge active: " + langPair + " (" + transcripts.size() + " real-time translated turns).");

        boolean gateMentioned = transcripts.stream().anyMatch(t ->
                (t.getEnglishGloss() != null && t.getEnglishGloss().toLowerCase().contains("gate")));
        boolean otpMentioned = transcripts.stream().anyMatch(t ->
                (t.getEnglishGloss() != null && t.getEnglishGloss().toLowerCase().contains("otp")));
        boolean codMentioned = transcripts.stream().anyMatch(t ->
                (t.getEnglishGloss() != null && (t.getEnglishGloss().toLowerCase().contains("upi")
                        || t.getEnglishGloss().toLowerCase().contains("cash")
                        || t.getEnglishGloss().toLowerCase().contains("345")
                        || t.getEnglishGloss().toLowerCase().contains("pay"))));
        boolean escalated = transcripts.stream().anyMatch(t ->
                t.getTriggerTags() != null && !t.getTriggerTags().isBlank());

        if (gateMentioned) {
            bullets.add("Drop-off coordination: Security / main gate handover location confirmed between customer and partner.");
        }
        if (otpMentioned) {
            bullets.add("Delivery verification: 4-digit delivery OTP handover discussed.");
        }
        if (codMentioned || "COD".equalsIgnoreCase(order.getPaymentMode())) {
            bullets.add("Payment & Collections: COD ₹" + order.getCodAmount() + " status is " + order.getCodStatus() + ".");
        }
        if (escalated) {
            bullets.add("ConvoZen Risk Monitor: Escalation trigger detected — full context synced to Operations Supervisor console.");
        } else {
            bullets.add("Conversation tone remained positive/neutral (avg sentiment " + String.format("%.2f", session.getAvgSentiment()) + ").");
        }

        return "• " + String.join("\n• ", bullets);
    }

    private String buildNextBestAction(List<String> triggers) {
        if (triggers.contains("Legal / Social Media Escalation Risk")) {
            return "Immediate supervisor intervention: Apologize in customer's native language, issue instant ₹100 goodwill voucher, and verify rider ETA.";
        }
        if (triggers.contains("Refund Demand") || triggers.contains("Cancellation Intent")) {
            return "Offer instant priority drop-off or zero-fee cancellation with automatic refund to original payment source.";
        }
        if (triggers.contains("Item Quality / Missing Issue")) {
            return "Trigger instant item replacement dispatch from nearest dark store or immediate wallet credit.";
        }
        if (triggers.contains("COD Billing Dispute")) {
            return "Cross-check invoice total and send itemized digital receipt + exact UPI link to customer.";
        }
        return "Proactively reassure customer with live rider ETA and transfer context to human supervisor.";
    }

    private boolean containsAny(String haystack, String... needles) {
        for (String n : needles) {
            if (haystack.contains(n)) return true;
        }
        return false;
    }
}
