package com.voiceguard.service;

import java.sql.Connection;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

import javax.sql.DataSource;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.voiceguard.config.VoiceGuardProperties;
import com.voiceguard.dto.SystemHealthResponse;

/**
 * Service responsible for reporting system readiness, configured thresholds,
 * and database connectivity status.
 */
@Service
public class SystemService {

    private static final Logger log = LoggerFactory.getLogger(SystemService.class);

    private final VoiceGuardProperties properties;
    private final DataSource dataSource;

    public SystemService(VoiceGuardProperties properties, DataSource dataSource) {
        this.properties = properties;
        this.dataSource = dataSource;
    }

    /**
     * Checks live MySQL connectivity and builds a structured system health summary.
     *
     * @return SystemHealthResponse containing app status, DB status, and thresholds
     */
    public SystemHealthResponse getSystemHealth() {
        String dbStatus = checkDatabaseConnectivity();

        Map<String, Long> thresholds = new LinkedHashMap<>();
        thresholds.put("highLatencyMs", properties.getThresholds().getHighLatencyMs());
        thresholds.put("asrLatencyMs", properties.getThresholds().getAsrLatencyMs());
        thresholds.put("llmLatencyMs", properties.getThresholds().getLlmLatencyMs());
        thresholds.put("ttsLatencyMs", properties.getThresholds().getTtsLatencyMs());

        String overallStatus = "UP".equals(dbStatus) ? "UP" : "DEGRADED";

        SystemHealthResponse response = new SystemHealthResponse();
        response.setApplicationName(properties.getApplication().getName());
        response.setVersion(properties.getApplication().getVersion());
        response.setStatus(overallStatus);
        response.setSimulationMode(properties.getApplication().isSimulationMode());
        response.setDatabaseStatus(dbStatus);
        response.setConfiguredThresholdsMs(thresholds);
        response.setTimestamp(Instant.now());
        return response;
    }

    private String checkDatabaseConnectivity() {
        try (Connection connection = dataSource.getConnection()) {
            if (connection.isValid(2)) {
                return "UP";
            }
            return "DOWN";
        } catch (Exception ex) {
            log.warn("Database connectivity check failed: {}", ex.getMessage());
            return "DOWN";
        }
    }
}
