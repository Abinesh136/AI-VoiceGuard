package com.quickvaani.service;

import com.quickvaani.model.DeliveryOrder;
import com.quickvaani.model.InboundTicket;
import com.quickvaani.repository.DeliveryOrderRepository;
import com.quickvaani.repository.InboundTicketRepository;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;

/**
 * ConvoZen Reference Test Case 3: Inbound Multilingual Delivery Support AI Agent.
 * Reference: https://convozen.ai/use-cases/inbound
 */
@Service
public class InboundAiAgentService {

    private final TranslationService translationService;
    private final DeliveryOrderRepository orderRepository;
    private final InboundTicketRepository inboundTicketRepository;
    private final SimpMessagingTemplate messagingTemplate;

    public InboundAiAgentService(TranslationService translationService,
                                 DeliveryOrderRepository orderRepository,
                                 InboundTicketRepository inboundTicketRepository,
                                 SimpMessagingTemplate messagingTemplate) {
        this.translationService = translationService;
        this.orderRepository = orderRepository;
        this.inboundTicketRepository = inboundTicketRepository;
        this.messagingTemplate = messagingTemplate;
    }

    public InboundTicket handleInboundQuery(String customerName, String orderCode, String queryText, String preferredLanguage) {
        String detectedLang = translationService.detectLanguage(queryText, preferredLanguage);
        TranslationService.TranslationResult toEnglish = translationService.translate(queryText, detectedLang, "en-IN", false);
        String englishQuery = toEnglish.translatedText();
        String lower = (queryText + " " + englishQuery).toLowerCase(Locale.ROOT);

        Optional<DeliveryOrder> orderOpt = (orderCode != null && !orderCode.isBlank())
                ? orderRepository.findByOrderCode(orderCode.trim())
                : orderRepository.findAllByOrderByCreatedAtDesc().stream().findFirst();

        String intent;
        String aiReplyEnglish;
        String resolutionStatus = "AI_RESOLVED";
        String routedTeam = "Inbound AI Bot";
        double confidence = 0.94;

        if (containsAny(lower, "missing", "damaged", "spoiled", "refund", "broken", "wrong item", "not in bag",
                "रिफंड", "मिसिंग", "ரீஃபண்ட்", "రిఫండ్", "ರೀಫಂಡ್", "റീഫണ്ട്", "রিফান্ড", "মিসিং", "खराब", "गहाळ")) {
            intent = "MISSING_ITEM_REFUND";
            aiReplyEnglish = "I am sorry about the missing or damaged item on "
                    + orderOpt.map(DeliveryOrder::getOrderCode).orElse("your order")
                    + ". I have logged an instant claim and smart-routed it to our Refunds & Quality Desk with full context for a fast wallet refund within 5 minutes.";
            resolutionStatus = "SMART_ROUTED";
            routedTeam = "Refunds & Quality Desk";
            confidence = 0.96;
        } else if (containsAny(lower, "address", "pin", "location", "gate", "tower", "flat", "change drop",
                "पता", "गेट", "पिन", "பின்", "கேட்", "గేట్", "ಗೇಟ್", "ഗേറ്റ്", "গেট", "टॉवर")) {
            intent = "ADDRESS_CHANGE";
            aiReplyEnglish = "Got it! I have updated the delivery drop note for "
                    + orderOpt.map(DeliveryOrder::getOrderCode).orElse("your active order")
                    + " and notified your delivery partner in their preferred language.";
            resolutionStatus = "AI_RESOLVED";
            routedTeam = "Live Dispatch Sync";
            confidence = 0.93;
        } else if (containsAny(lower, "cod", "cash", "upi", "payment", "change", "overcharge", "paid twice",
                "कैश", "पेमेंट", "பணம்", "చెల్లింపు", "ಪಾವತಿ", "പേയ്‌മെന്റ്", "পেমেন্ট", "कॅश")) {
            intent = "COD_DISPUTE";
            aiReplyEnglish = "I can help with your payment right away. You can pay the exact invoice amount via our verified UPI link, or our Collections Desk will review any discrepancy immediately.";
            resolutionStatus = containsAny(lower, "dispute", "overcharge", "twice") ? "SMART_ROUTED" : "AI_RESOLVED";
            routedTeam = "SMART_ROUTED".equals(resolutionStatus) ? "Collections & Billing Desk" : "Inbound AI Bot";
            confidence = 0.92;
        } else if (containsAny(lower, "late", "delay", "cancel", "angry", "waiting", "supervisor", "human",
                "देर", "कैंसल", "லேட்", "கேன்சல்", "ఆలస్యం", "తಡವಾಗಿದೆ", "വൈകി", "দেরি", "उशीर")) {
            intent = "DELIVERY_DELAY";
            String etaInfo = orderOpt.map(o -> o.getOrderCode() + " is currently " + o.getStatus() + " (ETA " + o.getEtaMinutes() + " mins).")
                    .orElse("Your order is being prioritized.");
            aiReplyEnglish = "I understand the urgency. " + etaInfo
                    + " I have alerted a live operations supervisor with your conversation summary for immediate priority assistance.";
            resolutionStatus = "ESCALATED";
            routedTeam = "Escalation Supervisors";
            confidence = 0.95;
        } else if (containsAny(lower, "where", "status", "track", "eta", "kahan", "enge", "ekkada", "ellide", "evide", "kothay", "kuthe", "order",
                "ऑर्डर", "कहाँ", "ஆர்டர்", "எங்கே", "ఆర్డర్", "ఎక్కడ", "ಆರ್ಡರ್", "ಎಲ್ಲಿದೆ", "ഓർഡർ", "എവിടെ", "অর্ডার", "কোথায়", "कुठे")) {
            intent = "ORDER_TRACKING";
            aiReplyEnglish = orderOpt.map(o ->
                    "Your order " + o.getOrderCode() + " is currently " + o.getStatus().replace('_', ' ')
                            + " and arriving in approximately " + o.getEtaMinutes() + " minutes (" + o.getDistanceKm()
                            + " km away). Your 4-digit delivery OTP is " + o.getDeliveryOtp() + "."
            ).orElse("Your latest order is packed and out for express delivery shortly.");
            resolutionStatus = "AI_RESOLVED";
            routedTeam = "Inbound AI Bot";
            confidence = 0.97;
        } else {
            intent = "GENERAL_FAQ";
            aiReplyEnglish = "Hello! QuickVaani AI Support is here 24/7 in 8 Indian languages. You can ask about live order tracking, delivery address updates, UPI/COD payment links, or instant refunds.";
            confidence = 0.89;
        }

        // Translate AI reply back into the customer's detected Indian language
        String localizedReply = detectedLang.equals("en-IN")
                ? aiReplyEnglish
                : translationService.translate(aiReplyEnglish, "en-IN", detectedLang, false).translatedText();

        InboundTicket ticket = new InboundTicket();
        ticket.setTicketCode("IN-" + (9040 + ThreadLocalRandom.current().nextInt(10, 900)));
        ticket.setOrderCode(orderOpt.map(DeliveryOrder::getOrderCode).orElse(orderCode));
        ticket.setCustomerName(customerName == null || customerName.isBlank() ? "Customer" : customerName);
        ticket.setDetectedLanguage(detectedLang);
        ticket.setOriginalQuery(queryText);
        ticket.setEnglishTranslation(englishQuery);
        ticket.setDetectedIntent(intent);
        ticket.setAiResponseEnglish(aiReplyEnglish);
        ticket.setAiResponseLocalized(localizedReply);
        ticket.setConfidenceScore(confidence);
        ticket.setResolutionStatus(resolutionStatus);
        ticket.setRoutedTeam(routedTeam);
        ticket.setCreatedAt(LocalDateTime.now());

        InboundTicket saved = inboundTicketRepository.save(ticket);
        messagingTemplate.convertAndSend("/topic/ops/inbound", saved);
        return saved;
    }

    private boolean containsAny(String haystack, String... needles) {
        for (String n : needles) {
            if (haystack.contains(n)) return true;
        }
        return false;
    }
}
