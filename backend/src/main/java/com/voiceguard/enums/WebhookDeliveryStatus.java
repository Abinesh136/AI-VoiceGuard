package com.voiceguard.enums;

/**
 * Delivery outcome statuses for webhook HTTP attempts.
 */
public enum WebhookDeliveryStatus {
    SUCCESS,
    FAILED,
    RETRYING,
    TIMEOUT
}
