package com.quickvaani.config;

import com.quickvaani.model.*;
import com.quickvaani.repository.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Component
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final DeliveryOrderRepository orderRepository;
    private final CallSessionRepository callSessionRepository;
    private final CallTranscriptRepository callTranscriptRepository;
    private final EscalationAlertRepository escalationAlertRepository;
    private final CodCollectionRepository codCollectionRepository;
    private final InboundTicketRepository inboundTicketRepository;

    public DataInitializer(UserRepository userRepository,
                           DeliveryOrderRepository orderRepository,
                           CallSessionRepository callSessionRepository,
                           CallTranscriptRepository callTranscriptRepository,
                           EscalationAlertRepository escalationAlertRepository,
                           CodCollectionRepository codCollectionRepository,
                           InboundTicketRepository inboundTicketRepository) {
        this.userRepository = userRepository;
        this.orderRepository = orderRepository;
        this.callSessionRepository = callSessionRepository;
        this.callTranscriptRepository = callTranscriptRepository;
        this.escalationAlertRepository = escalationAlertRepository;
        this.codCollectionRepository = codCollectionRepository;
        this.inboundTicketRepository = inboundTicketRepository;
    }

    @Override
    public void run(String... args) {
        if (userRepository.count() > 0) {
            return;
        }

        User priya = userRepository.save(new User(
                "Priya Sundaram", "+91-98401-11223", "CUSTOMER", "ta-IN", true, "PS", 4.9, null));
        User arjun = userRepository.save(new User(
                "Arjun Reddy", "+91-98480-33445", "CUSTOMER", "kn-IN", true, "AR", 4.8, null));
        User lakshmi = userRepository.save(new User(
                "Lakshmi Rao", "+91-98490-77661", "CUSTOMER", "te-IN", true, "LR", 4.7, null));
        User ravi = userRepository.save(new User(
                "Ravi Kumar", "+91-98111-55667", "PARTNER", "hi-IN", true, "RK", 4.9, "KA-03-EV-4821 • Electric Scooter"));
        userRepository.save(new User(
                "Ananya Patel", "+91-99000-77889", "SUPERVISOR", "en-IN", true, "AP", 5.0, null));

        // Active Order #QD-4821 (Tamil Customer <-> Hindi Partner, COD ₹345)
        DeliveryOrder activeOrder = new DeliveryOrder();
        activeOrder.setOrderCode("QD-4821");
        activeOrder.setCustomerId(priya.getId());
        activeOrder.setPartnerId(ravi.getId());
        activeOrder.setItemsSummary("A2 Cow Milk (1L), Tender Coconut (2), Fresh Paneer (200g), Alphonso Mangoes (1kg)");
        activeOrder.setTotalAmount(new BigDecimal("345.00"));
        activeOrder.setPaymentMode("COD");
        activeOrder.setCodAmount(new BigDecimal("345.00"));
        activeOrder.setCodStatus("PENDING");
        activeOrder.setStatus("OUT_FOR_DELIVERY");
        activeOrder.setPickupAddress("QuickVaani Dark Store - Indiranagar, Bengaluru");
        activeOrder.setDropAddress("Tower B, Prestige Ferns, Bellandur, Bengaluru");
        activeOrder.setDeliveryOtp("4829");
        activeOrder.setEtaMinutes(7);
        activeOrder.setDistanceKm(0.8);
        activeOrder.setDeliveryInstructions("Leave at security gate if bell is not answered.");
        activeOrder = orderRepository.save(activeOrder);

        // Completed Order #QD-4819 (Kannada Customer <-> Hindi Partner)
        DeliveryOrder completedOrder = new DeliveryOrder();
        completedOrder.setOrderCode("QD-4819");
        completedOrder.setCustomerId(arjun.getId());
        completedOrder.setPartnerId(ravi.getId());
        completedOrder.setItemsSummary("Filter Coffee Decoction, Idli Batter (1kg), Fresh Curry Leaves");
        completedOrder.setTotalAmount(new BigDecimal("218.00"));
        completedOrder.setPaymentMode("PREPAID");
        completedOrder.setCodAmount(BigDecimal.ZERO);
        completedOrder.setCodStatus("NOT_APPLICABLE");
        completedOrder.setStatus("DELIVERED");
        completedOrder.setPickupAddress("QuickVaani Dark Store - Indiranagar, Bengaluru");
        completedOrder.setDropAddress("HSR Layout Sector 2, Bengaluru");
        completedOrder.setDeliveryOtp("7193");
        completedOrder.setEtaMinutes(0);
        completedOrder.setDistanceKm(0.0);
        completedOrder = orderRepository.save(completedOrder);

        // Escalated Demo Order #QD-4815 (Telugu Customer <-> Hindi Partner)
        DeliveryOrder escalatedOrder = new DeliveryOrder();
        escalatedOrder.setOrderCode("QD-4815");
        escalatedOrder.setCustomerId(lakshmi.getId());
        escalatedOrder.setPartnerId(ravi.getId());
        escalatedOrder.setItemsSummary("Cold Pressed Olive Oil, Greek Yogurt (2), Organic Strawberries");
        escalatedOrder.setTotalAmount(new BigDecimal("690.00"));
        escalatedOrder.setPaymentMode("COD");
        escalatedOrder.setCodAmount(new BigDecimal("690.00"));
        escalatedOrder.setCodStatus("UPI_LINK_SENT");
        escalatedOrder.setStatus("ARRIVING");
        escalatedOrder.setPickupAddress("QuickVaani Dark Store - Koramangala, Bengaluru");
        escalatedOrder.setDropAddress("Sobha Sunscape, Sarjapur Road, Bengaluru");
        escalatedOrder.setDeliveryOtp("5502");
        escalatedOrder.setEtaMinutes(3);
        escalatedOrder.setDistanceKm(0.3);
        escalatedOrder = orderRepository.save(escalatedOrder);

        // Seed COD Collection records (ConvoZen Test Case 2)
        CodCollection cod1 = new CodCollection();
        cod1.setOrderId(activeOrder.getId());
        cod1.setOrderCode(activeOrder.getOrderCode());
        cod1.setCustomerName(priya.getName());
        cod1.setPartnerName(ravi.getName());
        cod1.setAmount(new BigDecimal("345.00"));
        cod1.setPaymentStatus("PENDING");
        cod1.setPoliteGreetingVerified(true);
        cod1.setAmountDisclosedVerified(true);
        cod1.setUpiOrReceiptOffered(false);
        cod1.setPtpOrPaymentLogged(false);
        cod1.setComplianceViolations(0);
        cod1.setComplianceScore(94);
        cod1.setNotes("Ready for doorstep COD verification or instant UPI payment link.");
        codCollectionRepository.save(cod1);

        CodCollection cod2 = new CodCollection();
        cod2.setOrderId(escalatedOrder.getId());
        cod2.setOrderCode(escalatedOrder.getOrderCode());
        cod2.setCustomerName(lakshmi.getName());
        cod2.setPartnerName(ravi.getName());
        cod2.setAmount(new BigDecimal("690.00"));
        cod2.setPaymentStatus("UPI_LINK_SENT");
        cod2.setUpiLink("upi://pay?pa=quickvaani@icici&pn=QuickVaani&am=690.00&tn=QD-4815");
        cod2.setPtpTime("Today on arrival");
        cod2.setPoliteGreetingVerified(true);
        cod2.setAmountDisclosedVerified(true);
        cod2.setUpiOrReceiptOffered(true);
        cod2.setPtpOrPaymentLogged(true);
        cod2.setComplianceViolations(0);
        cod2.setComplianceScore(100);
        cod2.setNotes("All 4 ConvoZen compliance guardrails verified.");
        codCollectionRepository.save(cod2);

        // Seed Historical Call Sessions with AI Summaries
        CallSession hist1 = new CallSession();
        hist1.setSessionCode("CALL-QD-4819-01");
        hist1.setOrderId(completedOrder.getId());
        hist1.setCustomerId(arjun.getId());
        hist1.setPartnerId(ravi.getId());
        hist1.setCustomerLanguage("kn-IN");
        hist1.setPartnerLanguage("hi-IN");
        hist1.setStatus("ENDED");
        hist1.setAvgSentiment(0.55);
        hist1.setRiskLevel("LOW");
        hist1.setOutcomeTag("Resolved");
        hist1.setDurationSeconds(102);
        hist1.setStartedAt(LocalDateTime.now().minusMinutes(45));
        hist1.setEndedAt(LocalDateTime.now().minusMinutes(43));
        hist1.setAiSummary("• Multilingual bridge active: Kannada (ಕನ್ನಡ) ⇄ Hindi (हिन्दी) (4 real-time translated turns).\n• Customer instructed rider to hand parcel to HSR Sector 2 security desk.\n• 4-digit delivery OTP verified and handover completed smoothly.");
        hist1 = callSessionRepository.save(hist1);

        CallTranscript t1 = new CallTranscript();
        t1.setCallSessionId(hist1.getId());
        t1.setSpeakerRole("PARTNER");
        t1.setSpeakerName(ravi.getName());
        t1.setDetectedLanguage("hi-IN");
        t1.setOriginalText("नमस्ते! मैं आपका QuickVaani ऑर्डर लेकर मेन गेट पर पहुँच गया हूँ।");
        t1.setTargetLanguage("kn-IN");
        t1.setTranslatedText("ನಮಸ್ಕಾರ! ನಿಮ್ಮ QuickVaani ಆರ್ಡರ್ ತೆಗೆದುಕೊಂಡು ಮೇನ್ ಗೇಟ್ ಬಳಿ ಬಂದಿದ್ದೇನೆ.");
        t1.setEnglishGloss("Hello! I have reached the main gate with your QuickVaani order.");
        t1.setSentimentScore(0.5);
        callTranscriptRepository.save(t1);

        CallTranscript t2 = new CallTranscript();
        t2.setCallSessionId(hist1.getId());
        t2.setSpeakerRole("CUSTOMER");
        t2.setSpeakerName(arjun.getName());
        t2.setDetectedLanguage("kn-IN");
        t2.setOriginalText("ದಯವಿಟ್ಟು ಆರ್ಡರ್ ಅನ್ನು ಸೆಕ್ಯುರಿಟಿ ಗೇಟ್ ಬಳಿ ಇಡಿ.");
        t2.setTargetLanguage("hi-IN");
        t2.setTranslatedText("कृपया ऑर्डर सिक्योरिटी गेट पर रख दीजिए।");
        t2.setEnglishGloss("Please leave the order at the security gate.");
        t2.setSentimentScore(0.6);
        callTranscriptRepository.save(t2);

        // Seed Escalation Alert (ConvoZen Test Case 1)
        EscalationAlert esc = new EscalationAlert();
        esc.setOrderId(escalatedOrder.getId());
        esc.setOrderCode(escalatedOrder.getOrderCode());
        esc.setCustomerName(lakshmi.getName());
        esc.setDetectedLanguage("te-IN");
        esc.setTriggerType("Late Delivery Frustration + Refund Demand");
        esc.setSeverity("HIGH");
        esc.setSentimentScore(-0.68);
        esc.setUtteranceExcerpt("నా ఆర్డర్ ఎక్కడ ఉంది? చాలా ఆలస్యం అయింది, క్యాన్సిల్ చేసి రిఫండ్ ఇవ్వండి!");
        esc.setEnglishExcerpt("Where is my order? It is very late, cancel it and give me a refund!");
        esc.setContextSummary("Order QD-4815 (ARRIVING, ETA 3 min, COD ₹690). Customer spoke in Telugu (తెలుగు) with sharp sentiment drop (-0.68).");
        esc.setNextBestAction("Supervisor handoff: Reassure customer in Telugu that rider is 300m away and offer ₹50 late-delivery wallet credit.");
        esc.setHandoffStatus("OPEN");
        esc.setCreatedAt(LocalDateTime.now().minusMinutes(6));
        escalationAlertRepository.save(esc);

        // Seed Inbound Multilingual Support Tickets (ConvoZen Test Case 3 across Telugu, Bengali, Marathi, Malayalam)
        InboundTicket in1 = new InboundTicket();
        in1.setTicketCode("IN-9042");
        in1.setOrderCode("QD-4821");
        in1.setCustomerName("Karthik V.");
        in1.setDetectedLanguage("te-IN");
        in1.setOriginalQuery("నా ఆర్డర్ స్టేటస్ ఏమిటి? ఎప్పుడు వస్తుంది?");
        in1.setEnglishTranslation("What is my order status? When will it arrive?");
        in1.setDetectedIntent("ORDER_TRACKING");
        in1.setAiResponseEnglish("Your order QD-4821 is currently OUT FOR DELIVERY and arriving in approximately 7 minutes.");
        in1.setAiResponseLocalized("మీ ఆర్డర్ QD-4821 ప్రస్తుతం డెలివరీ కోసం బయలుదేరింది మరియు సుమారు 7 నిమిషాల్లో చేరుకుంటుంది.");
        in1.setConfidenceScore(0.97);
        in1.setResolutionStatus("AI_RESOLVED");
        in1.setRoutedTeam("Inbound AI Bot");
        inboundTicketRepository.save(in1);

        InboundTicket in2 = new InboundTicket();
        in2.setTicketCode("IN-9043");
        in2.setOrderCode("QD-4819");
        in2.setCustomerName("Sohini Chatterjee");
        in2.setDetectedLanguage("bn-IN");
        in2.setOriginalQuery("বাক্সের মধ্যে একটি আইটেম মিসিং আছে, রিফান্ড চাই।");
        in2.setEnglishTranslation("One item is missing from the box, I need a refund.");
        in2.setDetectedIntent("MISSING_ITEM_REFUND");
        in2.setAiResponseEnglish("Instant missing-item claim logged and smart-routed to Refunds & Quality Desk with full order context.");
        in2.setAiResponseLocalized("মিসিং আইটেমের জন্য তাত্ক্ষণিক রিফান্ড ক্লেম লগ করা হয়েছে এবং আমাদের রিফান্ড ডেস্কে পাঠানো হয়েছে।");
        in2.setConfidenceScore(0.96);
        in2.setResolutionStatus("SMART_ROUTED");
        in2.setRoutedTeam("Refunds & Quality Desk");
        inboundTicketRepository.save(in2);

        InboundTicket in3 = new InboundTicket();
        in3.setTicketCode("IN-9044");
        in3.setOrderCode("QD-4821");
        in3.setCustomerName("Rohan Deshmukh");
        in3.setDetectedLanguage("mr-IN");
        in3.setOriginalQuery("कृपया डिलिव्हरी पिन टॉवर B मेन गेटवर अपडेट करा.");
        in3.setEnglishTranslation("Please update the delivery pin to Tower B Main Gate.");
        in3.setDetectedIntent("ADDRESS_CHANGE");
        in3.setAiResponseEnglish("Delivery drop pin updated to Tower B Main Gate and synced with your delivery partner.");
        in3.setAiResponseLocalized("डिलिव्हरी पिन टॉवर B मेन गेटवर अपडेट केला आहे आणि तुमच्या डिलिव्हरी पार्टनरला कळवले आहे.");
        in3.setConfidenceScore(0.94);
        in3.setResolutionStatus("AI_RESOLVED");
        in3.setRoutedTeam("Live Dispatch Sync");
        inboundTicketRepository.save(in3);

        InboundTicket in4 = new InboundTicket();
        in4.setTicketCode("IN-9045");
        in4.setOrderCode("QD-4815");
        in4.setCustomerName("Meera Nair");
        in4.setDetectedLanguage("ml-IN");
        in4.setOriginalQuery("ക്യാഷ് ഓൺ ഡെലിവറിക്ക് UPI ലിങ്ക് അയയ്ക്കാമോ?");
        in4.setEnglishTranslation("Can you send a UPI link for Cash on Delivery?");
        in4.setDetectedIntent("COD_DISPUTE");
        in4.setAiResponseEnglish("Yes! You can pay the exact COD invoice amount securely via our verified UPI payment link.");
        in4.setAiResponseLocalized("അതെ! ഞങ്ങളുടെ വെരിഫൈഡ് UPI പേയ്‌മെന്റ് ലിങ്ക് വഴി നിങ്ങൾക്ക് കൃത്യമായ COD തുക സുരക്ഷിതമായി അടയ്ക്കാം.");
        in4.setConfidenceScore(0.95);
        in4.setResolutionStatus("AI_RESOLVED");
        in4.setRoutedTeam("Inbound AI Bot");
        inboundTicketRepository.save(in4);
    }
}
