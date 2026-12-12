package com.quickvaani.service;

import com.quickvaani.model.CodCollection;
import com.quickvaani.model.DeliveryOrder;
import com.quickvaani.repository.CodCollectionRepository;
import com.quickvaani.repository.DeliveryOrderRepository;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Optional;

/**
 * ConvoZen Reference Test Case 2: Collections & COD Payment Resolution.
 * Reference: https://convozen.ai/use-cases/collections
 */
@Service
public class CodCollectionsService {

    private final CodCollectionRepository codCollectionRepository;
    private final DeliveryOrderRepository orderRepository;
    private final SimpMessagingTemplate messagingTemplate;

    public CodCollectionsService(CodCollectionRepository codCollectionRepository,
                                 DeliveryOrderRepository orderRepository,
                                 SimpMessagingTemplate messagingTemplate) {
        this.codCollectionRepository = codCollectionRepository;
        this.orderRepository = orderRepository;
        this.messagingTemplate = messagingTemplate;
    }

    public CodCollection ensureCodRecord(DeliveryOrder order, String customerName, String partnerName) {
        Optional<CodCollection> existing = codCollectionRepository.findByOrderId(order.getId());
        if (existing.isPresent()) {
            return existing.get();
        }
        CodCollection cod = new CodCollection();
        cod.setOrderId(order.getId());
        cod.setOrderCode(order.getOrderCode());
        cod.setCustomerName(customerName);
        cod.setPartnerName(partnerName);
        cod.setAmount(order.getCodAmount());
        cod.setPaymentStatus(order.getCodStatus() == null || "NOT_APPLICABLE".equals(order.getCodStatus())
                ? "PENDING" : order.getCodStatus());
        cod.setComplianceScore(100);
        return codCollectionRepository.save(cod);
    }

    public CodCollection evaluateUtteranceForGuardrails(Long orderId, String speakerRole, String englishText) {
        Optional<CodCollection> opt = codCollectionRepository.findByOrderId(orderId);
        if (opt.isEmpty() || englishText == null) return null;

        CodCollection cod = opt.get();
        String lower = englishText.toLowerCase(Locale.ROOT);

        if ("PARTNER".equalsIgnoreCase(speakerRole)) {
            if (containsAny(lower, "hello", "namaste", "vanakkam", "namaskaram", "please", "sir", "ma'am", "good")) {
                cod.setPoliteGreetingVerified(true);
            }
            if (containsAny(lower, "cash", "cod", "amount", "rupees", "₹", "345", "pay", "bill", "total")) {
                cod.setAmountDisclosedVerified(true);
            }
            if (containsAny(lower, "upi", "qr", "link", "receipt", "gpay", "phonepe", "digital")) {
                cod.setUpiOrReceiptOffered(true);
            }
            // Check tone / script compliance violation
            if (containsAny(lower, "stupid", "shut up", "pay right now or else", "don't waste my time", "idiot", "threat")) {
                cod.setComplianceViolations((cod.getComplianceViolations() == null ? 0 : cod.getComplianceViolations()) + 1);
                cod.setNotes("Compliance Guardrail Flag: Harsh tone detected during COD interaction.");
            }
        } else if ("CUSTOMER".equalsIgnoreCase(speakerRole)) {
            if (containsAny(lower, "will pay", "paying now", "via upi", "paid", "sending money", "cash ready", "coming with cash")) {
                cod.setPtpOrPaymentLogged(true);
                if ("PENDING".equals(cod.getPaymentStatus())) {
                    cod.setPaymentStatus("PTP_SCHEDULED");
                    cod.setPtpTime("On doorstep handover (Today)");
                }
            }
            if (containsAny(lower, "wrong amount", "overcharg", "already paid", "dispute", "not paying", "short change")) {
                cod.setPaymentStatus("DISPUTED");
                cod.setDisputeReason("Customer reported COD discrepancy: " + englishText);
            }
        }

        recalculateComplianceScore(cod);
        CodCollection saved = codCollectionRepository.save(cod);
        messagingTemplate.convertAndSend("/topic/ops/collections", saved);
        return saved;
    }

    public CodCollection sendUpiLink(Long orderId) {
        CodCollection cod = codCollectionRepository.findByOrderId(orderId)
                .orElseThrow(() -> new IllegalArgumentException("No COD record for order " + orderId));
        cod.setUpiLink("upi://pay?pa=quickvaani@icici&pn=QuickVaani&am=" + cod.getAmount() + "&tn=" + cod.getOrderCode());
        cod.setPaymentStatus("UPI_LINK_SENT");
        cod.setUpiOrReceiptOffered(true);
        cod.setAmountDisclosedVerified(true);
        cod.setPoliteGreetingVerified(true);
        cod.setNotes("UPI payment link dispatched via SMS & in-app notification at " + LocalDateTime.now().toLocalTime().withNano(0));
        recalculateComplianceScore(cod);
        CodCollection saved = codCollectionRepository.save(cod);

        orderRepository.findById(orderId).ifPresent(o -> {
            o.setCodStatus("UPI_LINK_SENT");
            orderRepository.save(o);
            messagingTemplate.convertAndSend("/topic/orders/" + o.getId(), o);
        });
        messagingTemplate.convertAndSend("/topic/ops/collections", saved);
        return saved;
    }

    public CodCollection logPromiseToPay(Long orderId, String ptpTime) {
        CodCollection cod = codCollectionRepository.findByOrderId(orderId)
                .orElseThrow(() -> new IllegalArgumentException("No COD record for order " + orderId));
        cod.setPaymentStatus("PTP_SCHEDULED");
        cod.setPtpTime(ptpTime == null || ptpTime.isBlank() ? "Today at Doorstep Handover" : ptpTime);
        cod.setPtpOrPaymentLogged(true);
        cod.setNotes("Promise-to-Pay logged: " + cod.getPtpTime());
        recalculateComplianceScore(cod);
        CodCollection saved = codCollectionRepository.save(cod);

        orderRepository.findById(orderId).ifPresent(o -> {
            o.setCodStatus("PTP_SCHEDULED");
            orderRepository.save(o);
            messagingTemplate.convertAndSend("/topic/orders/" + o.getId(), o);
        });
        messagingTemplate.convertAndSend("/topic/ops/collections", saved);
        return saved;
    }

    public CodCollection markPaid(Long orderId, String mode) {
        CodCollection cod = codCollectionRepository.findByOrderId(orderId)
                .orElseThrow(() -> new IllegalArgumentException("No COD record for order " + orderId));
        cod.setPaymentStatus("PAID");
        cod.setPoliteGreetingVerified(true);
        cod.setAmountDisclosedVerified(true);
        cod.setUpiOrReceiptOffered(true);
        cod.setPtpOrPaymentLogged(true);
        cod.setNotes("COD ₹" + cod.getAmount() + " verified paid via " + (mode == null ? "UPI" : mode) + ".");
        recalculateComplianceScore(cod);
        CodCollection saved = codCollectionRepository.save(cod);

        orderRepository.findById(orderId).ifPresent(o -> {
            o.setCodStatus("PAID");
            orderRepository.save(o);
            messagingTemplate.convertAndSend("/topic/orders/" + o.getId(), o);
        });
        messagingTemplate.convertAndSend("/topic/ops/collections", saved);
        return saved;
    }

    public CodCollection flagDispute(Long orderId, String reason) {
        CodCollection cod = codCollectionRepository.findByOrderId(orderId)
                .orElseThrow(() -> new IllegalArgumentException("No COD record for order " + orderId));
        cod.setPaymentStatus("DISPUTED");
        cod.setDisputeReason(reason == null || reason.isBlank() ? "Customer disputed COD total" : reason);
        cod.setNotes("Routed to Collections Dispute Desk: " + cod.getDisputeReason());
        recalculateComplianceScore(cod);
        CodCollection saved = codCollectionRepository.save(cod);

        orderRepository.findById(orderId).ifPresent(o -> {
            o.setCodStatus("DISPUTED");
            orderRepository.save(o);
            messagingTemplate.convertAndSend("/topic/orders/" + o.getId(), o);
        });
        messagingTemplate.convertAndSend("/topic/ops/collections", saved);
        return saved;
    }

    private void recalculateComplianceScore(CodCollection cod) {
        int checksPassed = 0;
        if (Boolean.TRUE.equals(cod.getPoliteGreetingVerified())) checksPassed++;
        if (Boolean.TRUE.equals(cod.getAmountDisclosedVerified())) checksPassed++;
        if (Boolean.TRUE.equals(cod.getUpiOrReceiptOffered())) checksPassed++;
        if (Boolean.TRUE.equals(cod.getPtpOrPaymentLogged())) checksPassed++;
        int violations = cod.getComplianceViolations() == null ? 0 : cod.getComplianceViolations();
        int base = Math.max(70, 60 + (checksPassed * 10));
        cod.setComplianceScore(Math.max(0, Math.min(100, base - (violations * 25))));
    }

    private boolean containsAny(String haystack, String... needles) {
        for (String n : needles) {
            if (haystack.contains(n)) return true;
        }
        return false;
    }
}
