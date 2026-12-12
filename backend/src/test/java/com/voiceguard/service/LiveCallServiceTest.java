package com.voiceguard.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import com.voiceguard.dto.CallResponse;
import com.voiceguard.dto.LiveCallEndRequest;
import com.voiceguard.dto.LiveCallStartRequest;
import com.voiceguard.dto.LiveTurnResponse;
import com.voiceguard.dto.LiveUtteranceRequest;
import com.voiceguard.enums.CallStatus;
import com.voiceguard.enums.ComponentType;

@SpringBootTest
@ActiveProfiles("test")
class LiveCallServiceTest {

    @Autowired
    private LiveCallService liveCallService;

    @Test
    @DisplayName("Should orchestrate live call start, noisy ASR turn with instant RCA, and call completion")
    void shouldRunEndToEndLiveCallLifecycle() {
        LiveCallStartRequest startReq = new LiveCallStartRequest();
        startReq.setAgentId("AGENT-FLIGHT-01");
        startReq.setLanguage("en-IN");
        startReq.setSimulated(false);

        CallResponse started = liveCallService.startCall(startReq);
        assertThat(started.getCallId()).startsWith("CALL-LIVE-");
        assertThat(started.getCallStatus()).isEqualTo(CallStatus.IN_PROGRESS);
        assertThat(started.getDataOriginLabel()).isEqualTo("LIVE_SESSION");

        assertThat(liveCallService.getActiveCalls())
                .extracting(CallResponse::getCallId)
                .contains(started.getCallId());

        LiveUtteranceRequest utteranceReq = new LiveUtteranceRequest();
        utteranceReq.setSpokenText("I want to cancel my flight.");
        utteranceReq.setFaultProfile("NOISY_ASR");
        utteranceReq.setAutoRunRca(true);

        LiveTurnResponse turn = liveCallService.processUtterance(started.getCallId(), utteranceReq);
        assertThat(turn.getSpeechAnalysis()).isNotNull();
        assertThat(turn.getSpeechAnalysis().isIntentFlipDetected()).isTrue();
        assertThat(turn.getSpeechAnalysis().getWordErrorRate()).isGreaterThan(0.0);
        assertThat(turn.getEvents()).hasSize(3); // ASR + LLM + TTS
        assertThat(turn.getDetectedFailures()).isNotEmpty();
        assertThat(turn.getRcaReport()).isNotNull();
        assertThat(turn.getRcaReport().getAffectedComponent()).isEqualTo(ComponentType.ASR);
        assertThat(turn.getRcaReport().getSupportingEvidence()).contains("Speech Processing Telemetry");

        LiveCallEndRequest endReq = new LiveCallEndRequest();
        endReq.setDropped(false);
        endReq.setTriggerWebhook(true);
        endReq.setSimulateWebhookFailure(false);

        LiveTurnResponse ended = liveCallService.endCall(started.getCallId(), endReq);
        assertThat(ended.getCall().getCallStatus()).isEqualTo(CallStatus.FAILED);
        assertThat(ended.getCall().getCallEndTime()).isNotNull();
        assertThat(ended.getEvents()).hasSize(2); // TELEPHONY + WEBHOOK
    }
}
