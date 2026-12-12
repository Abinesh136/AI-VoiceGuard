package com.voiceguard.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import java.sql.Connection;
import java.sql.SQLException;

import javax.sql.DataSource;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.voiceguard.config.VoiceGuardProperties;
import com.voiceguard.dto.SystemHealthResponse;

@ExtendWith(MockitoExtension.class)
class SystemServiceTest {

    @Mock
    private DataSource dataSource;

    @Mock
    private Connection connection;

    private VoiceGuardProperties properties;
    private SystemService systemService;

    @BeforeEach
    void setUp() {
        properties = new VoiceGuardProperties();
        systemService = new SystemService(properties, dataSource);
    }

    @Test
    @DisplayName("Should return UP status when database connection is valid")
    void shouldReturnUpWhenDatabaseIsValid() throws SQLException {
        when(dataSource.getConnection()).thenReturn(connection);
        when(connection.isValid(2)).thenReturn(true);

        SystemHealthResponse response = systemService.getSystemHealth();

        assertThat(response.getApplicationName()).isEqualTo("VoiceGuard");
        assertThat(response.getStatus()).isEqualTo("UP");
        assertThat(response.getDatabaseStatus()).isEqualTo("UP");
        assertThat(response.isSimulationMode()).isTrue();
        assertThat(response.getConfiguredThresholdsMs())
                .containsEntry("highLatencyMs", 1500L)
                .containsEntry("asrLatencyMs", 600L)
                .containsEntry("llmLatencyMs", 800L)
                .containsEntry("ttsLatencyMs", 500L);
        assertThat(response.getTimestamp()).isNotNull();
    }

    @Test
    @DisplayName("Should return DEGRADED status when database connection fails")
    void shouldReturnDegradedWhenDatabaseFails() throws SQLException {
        when(dataSource.getConnection()).thenThrow(new SQLException("Connection refused"));

        SystemHealthResponse response = systemService.getSystemHealth();

        assertThat(response.getStatus()).isEqualTo("DEGRADED");
        assertThat(response.getDatabaseStatus()).isEqualTo("DOWN");
    }
}
