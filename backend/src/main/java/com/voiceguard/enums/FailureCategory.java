package com.voiceguard.enums;

/**
 * Standardized failure categories classified by the Failure Detection Engine.
 */
public enum FailureCategory {
    ASR_FAILURE,
    LLM_FAILURE,
    TTS_FAILURE,
    TELEPHONY_FAILURE,
    WEBHOOK_FAILURE,
    HIGH_LATENCY,
    UNKNOWN_FAILURE
}
