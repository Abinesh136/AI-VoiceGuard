package com.voiceguard.dto;

import java.time.Instant;
import java.util.Map;

/**
 * DTO returned by the system health endpoint to verify Phase 1 setup.
 */
public class SystemHealthResponse {

    private String applicationName;
    private String version;
    private String status;
    private boolean simulationMode;
    private String databaseStatus;
    private Map<String, Long> configuredThresholdsMs;
    private Instant timestamp;

    public SystemHealthResponse() {
    }

    public SystemHealthResponse(
            String applicationName,
            String version,
            String status,
            boolean simulationMode,
            String databaseStatus,
            Map<String, Long> configuredThresholdsMs,
            Instant timestamp) {
        this.applicationName = applicationName;
        this.version = version;
        this.status = status;
        this.simulationMode = simulationMode;
        this.databaseStatus = databaseStatus;
        this.configuredThresholdsMs = configuredThresholdsMs;
        this.timestamp = timestamp;
    }

    public String getApplicationName() {
        return applicationName;
    }

    public void setApplicationName(String applicationName) {
        this.applicationName = applicationName;
    }

    public String getVersion() {
        return version;
    }

    public void setVersion(String version) {
        this.version = version;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public boolean isSimulationMode() {
        return simulationMode;
    }

    public void setSimulationMode(boolean simulationMode) {
        this.simulationMode = simulationMode;
    }

    public String getDatabaseStatus() {
        return databaseStatus;
    }

    public void setDatabaseStatus(String databaseStatus) {
        this.databaseStatus = databaseStatus;
    }

    public Map<String, Long> getConfiguredThresholdsMs() {
        return configuredThresholdsMs;
    }

    public void setConfiguredThresholdsMs(Map<String, Long> configuredThresholdsMs) {
        this.configuredThresholdsMs = configuredThresholdsMs;
    }

    public Instant getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(Instant timestamp) {
        this.timestamp = timestamp;
    }
}
