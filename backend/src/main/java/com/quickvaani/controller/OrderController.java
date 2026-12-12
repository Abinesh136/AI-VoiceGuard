package com.quickvaani.controller;

import com.quickvaani.model.DeliveryOrder;
import com.quickvaani.model.QuickMessage;
import com.quickvaani.model.User;
import com.quickvaani.repository.DeliveryOrderRepository;
import com.quickvaani.repository.QuickMessageRepository;
import com.quickvaani.repository.UserRepository;
import com.quickvaani.service.CodCollectionsService;
import com.quickvaani.service.TranslationService;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final DeliveryOrderRepository orderRepository;
    private final UserRepository userRepository;
    private final QuickMessageRepository quickMessageRepository;
    private final TranslationService translationService;
    private final CodCollectionsService codCollectionsService;
    private final SimpMessagingTemplate messagingTemplate;

    public OrderController(DeliveryOrderRepository orderRepository,
                           UserRepository userRepository,
                           QuickMessageRepository quickMessageRepository,
                           TranslationService translationService,
                           CodCollectionsService codCollectionsService,
                           SimpMessagingTemplate messagingTemplate) {
        this.orderRepository = orderRepository;
        this.userRepository = userRepository;
        this.quickMessageRepository = quickMessageRepository;
        this.translationService = translationService;
        this.codCollectionsService = codCollectionsService;
        this.messagingTemplate = messagingTemplate;
    }

    @GetMapping
    public List<Map<String, Object>> listOrders() {
        List<DeliveryOrder> orders = orderRepository.findAllByOrderByCreatedAtDesc();
        Map<Long, User> usersById = new HashMap<>();
        userRepository.findAll().forEach(u -> usersById.put(u.getId(), u));

        List<Map<String, Object>> enriched = new ArrayList<>();
        for (DeliveryOrder o : orders) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("order", o);
            item.put("customer", usersById.get(o.getCustomerId()));
            item.put("partner", usersById.get(o.getPartnerId()));
            enriched.add(item);
        }
        return enriched;
    }

    @PostMapping
    public Map<String, Object> createOrder(@RequestBody Map<String, Object> body) {
        User customer = userRepository.findByRole("CUSTOMER").stream().findFirst()
                .orElseThrow(() -> new IllegalStateException("No customer seeded"));
        User partner = userRepository.findByRole("PARTNER").stream().findFirst()
                .orElseThrow(() -> new IllegalStateException("No partner seeded"));

        if (body.get("customerId") != null) {
            customer = userRepository.findById(Long.valueOf(String.valueOf(body.get("customerId")))).orElse(customer);
        }

        String paymentMode = String.valueOf(body.getOrDefault("paymentMode", "COD")).toUpperCase();
        BigDecimal totalAmount = new BigDecimal(String.valueOf(body.getOrDefault("totalAmount", "345")));

        DeliveryOrder order = new DeliveryOrder();
        order.setOrderCode("QD-" + ThreadLocalRandom.current().nextInt(4900, 9999));
        order.setCustomerId(customer.getId());
        order.setPartnerId(partner.getId());
        order.setItemsSummary(String.valueOf(body.getOrDefault("itemsSummary", "Fresh Organic Milk, Farm Eggs (6), Sourdough Bread, Coriander")));
        order.setTotalAmount(totalAmount);
        order.setPaymentMode(paymentMode);
        order.setCodAmount("COD".equals(paymentMode) ? totalAmount : BigDecimal.ZERO);
        order.setCodStatus("COD".equals(paymentMode) ? "PENDING" : "NOT_APPLICABLE");
        order.setStatus("OUT_FOR_DELIVERY");
        order.setPickupAddress(String.valueOf(body.getOrDefault("pickupAddress", "QuickVaani Dark Store - Indiranagar, Bengaluru")));
        order.setDropAddress(String.valueOf(body.getOrDefault("dropAddress", "Tower B, Prestige Ferns, Bellandur, Bengaluru")));
        order.setDeliveryOtp(String.valueOf(ThreadLocalRandom.current().nextInt(1000, 9999)));
        order.setEtaMinutes(9);
        order.setDistanceKm(1.1);
        order.setDeliveryInstructions(String.valueOf(body.getOrDefault("deliveryInstructions", "Call when at main gate")));

        DeliveryOrder saved = orderRepository.save(order);
        if ("COD".equals(paymentMode)) {
            codCollectionsService.ensureCodRecord(saved, customer.getName(), partner.getName());
        }

        messagingTemplate.convertAndSend("/topic/orders", saved);
        return Map.of("order", saved, "customer", customer, "partner", partner);
    }

    @PatchMapping("/{id}/status")
    public DeliveryOrder updateStatus(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        DeliveryOrder order = orderRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Order not found: " + id));
        if (body.containsKey("status")) {
            String nextStatus = String.valueOf(body.get("status")).toUpperCase();
            order.setStatus(nextStatus);
            switch (nextStatus) {
                case "PACKED" -> { order.setEtaMinutes(11); order.setDistanceKm(1.8); }
                case "OUT_FOR_DELIVERY" -> { order.setEtaMinutes(7); order.setDistanceKm(0.8); }
                case "ARRIVING" -> { order.setEtaMinutes(2); order.setDistanceKm(0.1); }
                case "DELIVERED" -> { order.setEtaMinutes(0); order.setDistanceKm(0.0); }
                default -> {}
            }
        }
        DeliveryOrder saved = orderRepository.save(order);
        messagingTemplate.convertAndSend("/topic/orders/" + saved.getId(), saved);
        messagingTemplate.convertAndSend("/topic/orders", saved);
        return saved;
    }

    @GetMapping("/{id}/quick-messages")
    public List<QuickMessage> getQuickMessages(@PathVariable Long id) {
        return quickMessageRepository.findByOrderIdOrderByCreatedAtDesc(id);
    }

    @PostMapping("/{id}/quick-messages")
    public QuickMessage sendQuickMessage(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        DeliveryOrder order = orderRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Order not found: " + id));

        String senderRole = String.valueOf(body.getOrDefault("senderRole", "CUSTOMER")).toUpperCase();
        String senderName = String.valueOf(body.getOrDefault("senderName", "User"));
        String sourceLang = String.valueOf(body.getOrDefault("sourceLanguage", "ta-IN"));
        String targetLang = String.valueOf(body.getOrDefault("targetLanguage", "hi-IN"));
        String text = String.valueOf(body.getOrDefault("text", ""));
        boolean autoDetect = Boolean.parseBoolean(String.valueOf(body.getOrDefault("autoDetect", true)));

        TranslationService.TranslationResult tr = translationService.translate(text, sourceLang, targetLang, autoDetect);

        QuickMessage qm = new QuickMessage();
        qm.setOrderId(order.getId());
        qm.setSenderRole(senderRole);
        qm.setSenderName(senderName);
        qm.setSourceLanguage(tr.detectedSourceLanguage());
        qm.setOriginalText(tr.originalText());
        qm.setTargetLanguage(tr.targetLanguage());
        qm.setTranslatedText(tr.translatedText());

        QuickMessage saved = quickMessageRepository.save(qm);
        messagingTemplate.convertAndSend("/topic/orders/" + order.getId() + "/quick-messages", saved);
        return saved;
    }
}
