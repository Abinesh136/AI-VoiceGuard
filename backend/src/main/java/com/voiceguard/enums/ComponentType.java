package com.voiceguard.enums;

/**
 * Pipeline components monitored across a Voice AI call.
 */
public enum ComponentType {
    ASR,
    LLM,
    TTS,
    TELEPHONY,
    WEBHOOK,
    PIPELINE
}
