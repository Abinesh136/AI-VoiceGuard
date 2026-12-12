package com.quickvaani.controller;

import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;

import java.util.Map;

/**
 * WebRTC Signaling Broker over STOMP WebSocket.
 * Exchanges SDP Offers, Answers, ICE Candidates, and Ring/Accept/End call controls between Customer and Delivery Partner.
 */
@Controller
public class SignalingController {

    private final SimpMessagingTemplate messagingTemplate;

    public SignalingController(SimpMessagingTemplate messagingTemplate) {
        this.messagingTemplate = messagingTemplate;
    }

    @MessageMapping("/signal/{sessionCode}")
    public void relaySignal(@DestinationVariable String sessionCode, Map<String, Object> signalPayload) {
        messagingTemplate.convertAndSend("/topic/signal/" + sessionCode, signalPayload);
    }

    @MessageMapping("/ring/{orderId}")
    public void relayRing(@DestinationVariable Long orderId, Map<String, Object> ringPayload) {
        messagingTemplate.convertAndSend("/topic/orders/" + orderId + "/ring", ringPayload);
    }
}
