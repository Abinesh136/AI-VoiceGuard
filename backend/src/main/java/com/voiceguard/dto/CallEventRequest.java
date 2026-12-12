package com.voiceguard.dto;

import java.time.LocalDateTime;

import com.voiceguard.enums.ComponentType;
import com.voiceguard.enums.EventStatus;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

/**
 * Request DTO for recording a Voice AI pipeline component event.
 */
public class CallEventRequest {

    private String eventId;

    @NotBlank(message = "callId is required")
    private String callId;

    @NotNull(message = "component is required")
    private ComponentType component;

    @NotBlank(message = "eventType is required")
    private String eventType;

    @NotNull(message = "eventStatus is required")
    private EventStatus eventStatus;

    @NotNull(message = "latencyMs is required")
    @PositiveOrZero(message = "latencyMs must be zero or positive")
    private Long latencyMs;

    private String errorCode;
    private String errorMessage;
    private String eventPayload;

    @NotNull(message = "eventTimestamp is required")
    private LocalDateTime eventTimestamp;

    public CallEventRequest() {
    }

    public String getEventId() {
        return eventId;
    }

    public void setEventId(String eventId) {
        this.eventId = eventId;
    }

    public String getCallId() {
        return callId;
    }

    public void setCallId(String callId) {
        this.callId = callId;
    }

    public ComponentType getComponent() {
        return component;
    }

    public void setComponent(ComponentType component) {
        this.component = component;
    }

    public String getEventType() {
        return eventType;
    }

    public void setEventType(String eventType) {
        this.eventType = eventType;
    }

    public EventStatus getEventStatus() {
        return eventStatus;
    }

    public void setEventStatus(EventStatus eventStatus) {
        this.eventStatus = eventStatus;
    }

    public Long getLatencyMs() {
        return latencyMs;
    }

    public void setLatencyMs(Long latencyMs) {
        this.latencyMs = latencyMs;
    }

    public String getErrorCode() {
        return errorCode;
    }

    public void setErrorCode(String errorCode) {
        this.errorCode = errorCode;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }

    public String getEventPayload() {
        return eventPayload;
    }

    public void setEventPayload(String eventPayload) {
        this.eventPayload = eventPayload;
    }

    public LocalDateTime getEventTimestamp() {
        return eventTimestamp;
    }

    public void setEventTimestamp(LocalDateTime eventTimestamp) {
        this.eventTimestamp = eventTimestamp;
    }
}
