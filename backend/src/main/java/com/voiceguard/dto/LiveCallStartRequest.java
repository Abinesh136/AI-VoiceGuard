package com.voiceguard.dto;

import jakarta.validation.constraints.Size;

/**
 * Request payload to initiate a live Voice AI call session.
 */
public class LiveCallStartRequest {

    @Size(max = 64)
    private String agentId = "AGENT-FLIGHT-01";

    @Size(max = 32)
    private String language = "en-IN";

    @Size(max = 64)
    private String customerRef;

    private boolean simulated = false;

    public LiveCallStartRequest() {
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

    public String getCustomerRef() {
        return customerRef;
    }

    public void setCustomerRef(String customerRef) {
        this.customerRef = customerRef;
    }

    public boolean isSimulated() {
        return simulated;
    }

    public void setSimulated(boolean simulated) {
        this.simulated = simulated;
    }
}
