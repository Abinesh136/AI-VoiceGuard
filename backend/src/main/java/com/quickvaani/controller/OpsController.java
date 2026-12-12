package com.quickvaani.controller;

import com.quickvaani.model.*;
import com.quickvaani.repository.*;
import com.quickvaani.service.CodCollectionsService;
import com.quickvaani.service.InboundAiAgentService;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

@RestController
@RequestMapping("/api/ops")
public class OpsController {

    private final CallSessionRepository callSessionRepository;
    private final EscalationAlertRepository escalationAlertRepository;
    private final CodCollectionRepository codCollectionRepository;
    private final InboundTicketRepository inboundTicketRepository;
    private final CodCollectionsService codCollectionsService;
    private final InboundAiAgentService inboundAiAgentService;
    private final SimpMessagingTemplate messagingTemplate;

    public OpsController(CallSessionRepository callSessionRepository,
                         EscalationAlertRepository escalationAlertRepository,
                         CodCollectionRepository codCollectionRepository,
                         InboundTicketRepository inboundTicketRepository,
                         CodCollectionsService codCollectionsService,
                         InboundAiAgentService inboundAiAgentService,
                         SimpMessagingTemplate messagingTemplate) {
        this.callSessionRepository = callSessionRepository;
        this.escalationAlertRepository = escalationAlertRepository;
        this.codCollectionRepository = codCollectionRepository;
        this.inboundTicketRepository = inboundTicketRepository;
        this.codCollectionsService = codCollectionsService;
        this.inboundAiAgentService = inboundAiAgentService;
        this.messagingTemplate = messagingTemplate;
    }

    @GetMapping("/overview")
    public Map<String, Object> getOverview() {
        List<CallSession> allCalls = callSessionRepository.findAllByOrderByStartedAtDesc();
        List<EscalationAlert> alerts = escalationAlertRepository.findAllByOrderByCreatedAtDesc();
        List<CodCollection> collections = codCollectionRepository.findAllByOrderByUpdatedAtDesc();
        List<InboundTicket> tickets = inboundTicketRepository.findAllByOrderByCreatedAtDesc();

        long activeCalls = allCalls.stream().filter(c -> "ACTIVE".equals(c.getStatus()) || "RINGING".equals(c.getStatus())).count();
        long openEscalations = alerts.stream().filter(a -> "OPEN".equals(a.getHandoffStatus())).count();
        BigDecimal totalCodVerified = collections.stream()
                .filter(c -> "PAID".equals(c.getPaymentStatus()) || "UPI_LINK_SENT".equals(c.getPaymentStatus()))
                .map(CodCollection::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        double avgCompliance = collections.stream()
                .mapToInt(c -> c.getComplianceScore() == null ? 100 : c.getComplianceScore())
                .average().orElse(98.0);
        long aiResolvedInbound = tickets.stream().filter(t -> "AI_RESOLVED".equals(t.getResolutionStatus())).count();
        int inboundResolutionPct = tickets.isEmpty() ? 90 : (int) Math.round((aiResolvedInbound * 100.0) / tickets.size());

        Map<String, Object> kpis = new LinkedHashMap<>();
        kpis.put("activeCalls", activeCalls);
        kpis.put("totalCalls", allCalls.size());
        kpis.put("openEscalations", openEscalations);
        kpis.put("totalCodVerified", totalCodVerified);
        kpis.put("avgComplianceScore", Math.round(avgCompliance));
        kpis.put("inboundResolutionRate", inboundResolutionPct);

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("kpis", kpis);
        payload.put("escalations", alerts);
        payload.put("collections", collections);
        payload.put("inboundTickets", tickets);
        return payload;
    }

    // --- Test Case 1: Escalation Monitoring ---
    @GetMapping("/escalations")
    public List<EscalationAlert> listEscalations() {
        return escalationAlertRepository.findAllByOrderByCreatedAtDesc();
    }

    @PostMapping("/escalations/{id}/handoff")
    public EscalationAlert handoffToSupervisor(@PathVariable Long id, @RequestBody(required = false) Map<String, Object> body) {
        EscalationAlert alert = escalationAlertRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Alert not found: " + id));
        String supervisor = (body != null && body.get("supervisor") != null)
                ? String.valueOf(body.get("supervisor"))
                : "Ananya Patel (Senior Supervisor)";
        alert.setHandoffStatus("HANDED_OFF");
        alert.setAssignedSupervisor(supervisor);
        EscalationAlert saved = escalationAlertRepository.save(alert);
        messagingTemplate.convertAndSend("/topic/ops/escalations", saved);
        return saved;
    }

    @PostMapping("/escalations/{id}/resolve")
    public EscalationAlert resolveEscalation(@PathVariable Long id) {
        EscalationAlert alert = escalationAlertRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Alert not found: " + id));
        alert.setHandoffStatus("RESOLVED");
        alert.setResolvedAt(LocalDateTime.now());
        EscalationAlert saved = escalationAlertRepository.save(alert);
        messagingTemplate.convertAndSend("/topic/ops/escalations", saved);
        return saved;
    }

    // --- Test Case 2: Collections / COD Resolution ---
    @GetMapping("/collections")
    public List<CodCollection> listCollections() {
        return codCollectionRepository.findAllByOrderByUpdatedAtDesc();
    }

    @PostMapping("/collections/{orderId}/upi")
    public CodCollection sendUpi(@PathVariable Long orderId) {
        return codCollectionsService.sendUpiLink(orderId);
    }

    @PostMapping("/collections/{orderId}/ptp")
    public CodCollection logPtp(@PathVariable Long orderId, @RequestBody(required = false) Map<String, Object> body) {
        String time = body != null ? String.valueOf(body.getOrDefault("ptpTime", "Today at Doorstep Handover")) : null;
        return codCollectionsService.logPromiseToPay(orderId, time);
    }

    @PostMapping("/collections/{orderId}/paid")
    public CodCollection markPaid(@PathVariable Long orderId, @RequestBody(required = false) Map<String, Object> body) {
        String mode = body != null ? String.valueOf(body.getOrDefault("mode", "UPI")) : "UPI";
        return codCollectionsService.markPaid(orderId, mode);
    }

    @PostMapping("/collections/{orderId}/dispute")
    public CodCollection flagDispute(@PathVariable Long orderId, @RequestBody(required = false) Map<String, Object> body) {
        String reason = body != null ? String.valueOf(body.getOrDefault("reason", "Amount discrepancy reported")) : null;
        return codCollectionsService.flagDispute(orderId, reason);
    }

    // --- Test Case 3: Inbound Multilingual Support ---
    @GetMapping("/inbound")
    public List<InboundTicket> listInboundTickets() {
        return inboundTicketRepository.findAllByOrderByCreatedAtDesc();
    }

    @PostMapping("/inbound/query")
    public InboundTicket submitInboundQuery(@RequestBody Map<String, Object> body) {
        String customerName = String.valueOf(body.getOrDefault("customerName", "Priya Sundaram"));
        String orderCode = body.get("orderCode") != null ? String.valueOf(body.get("orderCode")) : null;
        String queryText = String.valueOf(body.getOrDefault("queryText", ""));
        String language = String.valueOf(body.getOrDefault("preferredLanguage", "en-IN"));
        return inboundAiAgentService.handleInboundQuery(customerName, orderCode, queryText, language);
    }
}
