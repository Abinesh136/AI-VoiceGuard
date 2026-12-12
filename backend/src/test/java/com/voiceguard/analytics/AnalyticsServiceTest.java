package com.voiceguard.analytics;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.voiceguard.config.VoiceGuardProperties;
import com.voiceguard.dto.AnalyticsDtos.AgentCallStat;
import com.voiceguard.dto.AnalyticsDtos.ComponentBreakdownResponse;
import com.voiceguard.dto.AnalyticsSummaryResponse;
import com.voiceguard.repository.CallRecordRepository;

@ExtendWith(MockitoExtension.class)
class AnalyticsServiceTest {

    @Mock
    private AnalyticsSqlRepository sqlRepository;

    @Mock
    private CallRecordRepository callRecordRepository;

    private AnalyticsService analyticsService;

    @BeforeEach
    void setUp() {
        VoiceGuardProperties properties = new VoiceGuardProperties();
        properties.getThresholds().setHighLatencyMs(1500L);
        analyticsService = new AnalyticsService(sqlRepository, callRecordRepository, properties);
    }

    @Test
    @DisplayName("Should compute KPI summary percentages, averages, and incident counts")
    void shouldComputeSummaryKpis() {
        Object[] summaryRow = new Object[] { 100L, 75L, 20L, 5L, 62.50, 910.25, 2850L };
        when(sqlRepository.fetchCallSummaryRow()).thenReturn(summaryRow);
        when(sqlRepository.fetchCategoryFailureCounts())
                .thenReturn(Collections.singletonList(new Object[] { "ASR_FAILURE", 12L }));
        when(sqlRepository.countHighLatencyCalls(1500L)).thenReturn(9L);
        when(sqlRepository.countWebhookFailures()).thenReturn(6L);
        when(sqlRepository.countOpenIncidents()).thenReturn(11L);

        AnalyticsSummaryResponse summary = analyticsService.getSummary();

        assertThat(summary.getTotalCalls()).isEqualTo(100L);
        assertThat(summary.getSuccessfulCalls()).isEqualTo(75L);
        assertThat(summary.getFailedCalls()).isEqualTo(25L);
        assertThat(summary.getSuccessPercentage()).isEqualByComparingTo(new BigDecimal("75.00"));
        assertThat(summary.getFailurePercentage()).isEqualByComparingTo(new BigDecimal("25.00"));
        assertThat(summary.getHighLatencyCalls()).isEqualTo(9L);
        assertThat(summary.getTopFailureCategory()).isEqualTo("ASR_FAILURE");
    }

    @Test
    @DisplayName("Should map component, category, language, and agent statistics")
    void shouldMapBreakdownsAndAgentStats() {
        when(sqlRepository.fetchComponentFailureCounts())
                .thenReturn(Collections.singletonList(new Object[] { "ASR", 8L }));
        when(sqlRepository.fetchCategoryFailureCounts())
                .thenReturn(Collections.singletonList(new Object[] { "ASR_FAILURE", 8L }));
        when(sqlRepository.fetchLanguageFailureStats())
                .thenReturn(Collections.singletonList(new Object[] { "en-IN", 50L, 10L }));
        when(sqlRepository.fetchAgentStats())
                .thenReturn(Collections.singletonList(new Object[] { "AGENT-01", 40L, 32L, 8L, 55.0, 820.0 }));

        ComponentBreakdownResponse breakdown = analyticsService.getComponentBreakdown();
        List<AgentCallStat> agents = analyticsService.getAgentStats();

        assertThat(breakdown.getByComponent()).hasSize(1);
        assertThat(breakdown.getByLanguage().get(0).getFailureRatePercent())
                .isEqualByComparingTo(new BigDecimal("20.00"));
        assertThat(agents).hasSize(1);
        assertThat(agents.get(0).getFailureRatePercent()).isEqualByComparingTo(new BigDecimal("20.00"));
    }
}
