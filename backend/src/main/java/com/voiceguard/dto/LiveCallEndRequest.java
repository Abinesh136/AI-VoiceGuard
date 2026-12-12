package com.voiceguard.dto;

import jakarta.validation.constraints.Size;

/**
 * Request payload to terminate an active live Voice AI call session.
 */
public class LiveCallEndRequest {

    private boolean dropped = false;

    @Size(max = 500)
    private String disconnectReason;

    private boolean triggerWebhook = true;

    private boolean simulateWebhookFailure = false;

    public LiveCallEndRequest() {
    }

    public boolean isDropped() {
        return dropped;
    }

    public void setDropped(boolean dropped) {
        this.dropped = dropped;
    }

    public String getDisconnectReason() {
        return disconnectReason;
    }

    public void setDisconnectReason(String disconnectReason) {
        this.disconnectReason = disconnectReason;
    }

    public boolean isTriggerWebhook() {
        return triggerWebhook;
    }

    public void setTriggerWebhook(boolean triggerWebhook) {
        this.triggerWebhook = triggerWebhook;
    }

    public boolean isSimulateWebhookFailure() {
        return simulateWebhookFailure;
    }

    public void setSimulateWebhookFailure(boolean simulateWebhookFailure) {
        this.simulateWebhookFailure = simulateWebhookFailure;
    }
}
