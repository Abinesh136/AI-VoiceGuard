package com.voiceguard.analytics;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import com.voiceguard.entity.CallEvent;
import com.voiceguard.entity.CallRecord;
import com.voiceguard.entity.FailureRecord;
import com.voiceguard.entity.WebhookLog;
import com.voiceguard.enums.CallStatus;
import com.voiceguard.enums.ComponentType;
import com.voiceguard.enums.EventStatus;
import com.voiceguard.enums.FailureCategory;
import com.voiceguard.enums.RcaStatus;
import com.voiceguard.enums.Severity;
import com.voiceguard.enums.WebhookDeliveryStatus;
import com.voiceguard.repository.CallRecordRepository;

@DataJpaTest
@Import(AnalyticsSqlRepository.class)
@ActiveProfiles("test")
class AnalyticsSqlRepositoryTest {

    @Autowired
    private AnalyticsSqlRepository sqlRepository;

    @Autowired
    private CallRecordRepository callRecordRepository;

    @Test
    @DisplayName("Native SQL analytics queries should execute cleanly against H2 MySQL mode")
    void shouldExecuteNativeAnalyticsQueries() {
        LocalDateTime now = LocalDateTime.of(2026, 12, 11, 10, 0, 0);

        CallRecord okCall = new CallRecord();
        okCall.setCallId("CALL-SQL-1");
        okCall.setAgentId("AGENT-01");
        okCall.setCustomerRef("CUST-SYN-1");
        okCall.setCallStatus(CallStatus.SUCCESS);
        okCall.setLanguage("en-IN");
        okCall.setDurationSeconds(60);
        okCall.setTotalLatencyMs(650L);
        okCall.setCallCost(new BigDecimal("0.0500"));
        okCall.setCallStartTime(now);
        CallEvent okEvt = new CallEvent();
        okEvt.setEventId("EVT-SQL-1");
        okEvt.setComponent(ComponentType.ASR);
        okEvt.setEventType("TRANSCRIPTION");
        okEvt.setEventStatus(EventStatus.SUCCESS);
        okEvt.setLatencyMs(220L);
        okEvt.setEventTimestamp(now.plusSeconds(1));
        okCall.addEvent(okEvt);

        CallRecord failCall = new CallRecord();
        failCall.setCallId("CALL-SQL-2");
        failCall.setAgentId("AGENT-01");
        failCall.setCustomerRef("CUST-SYN-2");
        failCall.setCallStatus(CallStatus.FAILED);
        failCall.setLanguage("hi-IN");
        failCall.setDurationSeconds(40);
        failCall.setTotalLatencyMs(2200L);
        failCall.setCallCost(new BigDecimal("0.0300"));
        failCall.setCallStartTime(now.plusHours(1));
        FailureRecord fr = new FailureRecord();
        fr.setFailureId("FAIL-SQL-1");
        fr.setComponent(ComponentType.LLM);
        fr.setFailureCategory(FailureCategory.LLM_FAILURE);
        fr.setSeverity(Severity.HIGH);
        fr.setErrorDescription("LLM timeout");
        fr.setDetectionTimestamp(now.plusHours(1));
        fr.setInvestigationStatus(RcaStatus.OPEN);
        failCall.addFailure(fr);

        WebhookLog wh = new WebhookLog();
        wh.setWebhookId("WH-SQL-1");
        wh.setDestinationEndpoint("https://crm.local/hook");
        wh.setHttpMethod("POST");
        wh.setHttpStatusCode(500);
        wh.setDeliveryStatus(WebhookDeliveryStatus.FAILED);
        wh.setRetryCount(2);
        wh.setRequestTimestamp(now.plusHours(1));
        failCall.addWebhookLog(wh);

        callRecordRepository.saveAll(List.of(okCall, failCall));

        Object[] summary = sqlRepository.fetchCallSummaryRow();
        assertThat(AnalyticsSqlRepository.toLong(summary[0])).isEqualTo(2L);
        assertThat(sqlRepository.countHighLatencyCalls(1500L)).isEqualTo(1L);
        assertThat(sqlRepository.countWebhookFailures()).isEqualTo(1L);
        assertThat(sqlRepository.countOpenIncidents()).isEqualTo(1L);
        assertThat(sqlRepository.fetchComponentFailureCounts()).isNotEmpty();
        assertThat(sqlRepository.fetchDailyTrends()).hasSize(1);
        assertThat(sqlRepository.fetchWeeklyTrends()).hasSize(1);
        assertThat(sqlRepository.fetchHighLatencyCallIdsAboveThresholdAndGlobalAvg(1500L, 10))
                .containsExactly("CALL-SQL-2");
    }
}
