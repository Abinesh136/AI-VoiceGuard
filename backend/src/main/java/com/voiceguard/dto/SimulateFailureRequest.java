package com.voiceguard.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Request DTO for intentionally injecting a simulated failure scenario for analyst investigation.
 */
public class SimulateFailureRequest {

    @NotBlank(message = "scenario is required (ASR_MISMATCH, LLM_TIMEOUT, TTS_ERROR, TELEPHONY_DROP, WEBHOOK_500, HIGH_LATENCY)")
    private String scenario;

    private String agentId = "AGENT-FLIGHT-01";
    private String language = "en-IN";
    private boolean autoRunDetection = true;
    private boolean autoGenerateRca = false;

    public SimulateFailureRequest() {
    }

    public String getScenario() {
        return scenario;
    }

    public void setScenario(String scenario) {
        this.scenario = scenario;
    }

    public String getAgentId() {
        return agentId;
    }

    public void setAgentId(String agentId) {
        this.agentId = agentId;
    }

    public String getLanguage() {
        return language;
    }

    public void setLanguage(String language) {
        this.language = language;
    }

    public boolean isAutoRunDetection() {
        return autoRunDetection;
    }

    public void setAutoRunDetection(boolean autoRunDetection) {
        this.autoRunDetection = autoRunDetection;
    }

    public boolean isAutoGenerateRca() {
        return autoGenerateRca;
    }

    public void setAutoGenerateRca(boolean autoGenerateRca) {
        this.autoGenerateRca = autoGenerateRca;
    }
}
