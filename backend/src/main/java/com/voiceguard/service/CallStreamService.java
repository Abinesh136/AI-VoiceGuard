package com.voiceguard.service;

import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedDeque;
import java.util.concurrent.CopyOnWriteArrayList;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import com.voiceguard.dto.CallEventResponse;
import com.voiceguard.dto.FailureResponse;
import com.voiceguard.dto.RcaReportResponse;

/**
 * Service managing real-time Server-Sent Events (SSE) connections and broadcasting
 * call pipeline events, live failure alerts, and RCA hypotheses to dashboard clients.
 */
@Service
public class CallStreamService {

    private static final Logger log = LoggerFactory.getLogger(CallStreamService.class);
    private static final int MAX_RECENT_EVENTS = 25;
    private static final int MAX_RECENT_ALERTS = 15;

    private final List<SseEmitter> emitters = new CopyOnWriteArrayList<>();
    private final Deque<CallEventResponse> recentEvents = new ConcurrentLinkedDeque<>();
    private final Deque<FailureResponse> recentFailures = new ConcurrentLinkedDeque<>();
    private final Deque<RcaReportResponse> recentRcas = new ConcurrentLinkedDeque<>();

    public SseEmitter registerClient() {
        SseEmitter emitter = new SseEmitter(30L * 60L * 1000L); // 30 minutes timeout

        emitters.add(emitter);
        log.info("New SSE client connected. Total active clients: {}", emitters.size());

        emitter.onCompletion(() -> {
            emitters.remove(emitter);
            log.debug("SSE client connection completed. Active clients: {}", emitters.size());
        });

        emitter.onTimeout(() -> {
            emitters.remove(emitter);
            log.debug("SSE client connection timed out. Active clients: {}", emitters.size());
        });

        emitter.onError(ex -> {
            emitters.remove(emitter);
            log.debug("SSE client connection error: {}. Active clients: {}", ex.getMessage(), emitters.size());
        });

        // Send initial connection ACK and replay recent live telemetry
        try {
            emitter.send(SseEmitter.event().name("connect").data("Connected to VoiceGuard Live Telemetry Stream"));
            for (CallEventResponse recent : recentEvents) {
                emitter.send(SseEmitter.event().name("call-event").data(recent, MediaType.APPLICATION_JSON));
            }
            for (FailureResponse failure : recentFailures) {
                emitter.send(SseEmitter.event().name("failure-alert").data(failure, MediaType.APPLICATION_JSON));
            }
            for (RcaReportResponse rca : recentRcas) {
                emitter.send(SseEmitter.event().name("rca-alert").data(rca, MediaType.APPLICATION_JSON));
            }
        } catch (Exception e) {
            emitters.remove(emitter);
            log.debug("Failed to initialize SSE client, removing emitter: {}", e.getMessage());
        }

        return emitter;
    }

    public int getActiveClientCount() {
        return emitters.size();
    }

    public void broadcastEvent(CallEventResponse event) {
        if (event == null) {
            return;
        }
        pushBounded(recentEvents, event, MAX_RECENT_EVENTS);
        broadcastPayload("call-event", event);
    }

    public void broadcastFailure(FailureResponse failure) {
        if (failure == null) {
            return;
        }
        pushBounded(recentFailures, failure, MAX_RECENT_ALERTS);
        broadcastPayload("failure-alert", failure);
    }

    public void broadcastRca(RcaReportResponse report) {
        if (report == null) {
            return;
        }
        pushBounded(recentRcas, report, MAX_RECENT_ALERTS);
        broadcastPayload("rca-alert", report);
    }

    private void broadcastPayload(String eventName, Object payload) {
        if (emitters.isEmpty()) {
            return;
        }

        List<SseEmitter> deadEmitters = new ArrayList<>();
        for (SseEmitter emitter : emitters) {
            try {
                emitter.send(SseEmitter.event().name(eventName).data(payload, MediaType.APPLICATION_JSON));
            } catch (Exception e) {
                deadEmitters.add(emitter);
                log.debug("Removing unreachable SSE client during {} broadcast: {}", eventName, e.getMessage());
            }
        }

        if (!deadEmitters.isEmpty()) {
            emitters.removeAll(deadEmitters);
            log.debug("Cleaned up {} stale SSE client(s). Active clients: {}", deadEmitters.size(), emitters.size());
        }
    }

    private <T> void pushBounded(Deque<T> deque, T item, int maxSize) {
        deque.addLast(item);
        while (deque.size() > maxSize) {
            deque.pollFirst();
        }
    }
}
