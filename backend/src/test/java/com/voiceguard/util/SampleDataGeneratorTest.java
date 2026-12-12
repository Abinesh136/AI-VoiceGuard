package com.voiceguard.util;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import com.voiceguard.dto.SimulateFailureRequest;
import com.voiceguard.dto.SimulationResultResponse;
import com.voiceguard.repository.CallRecordRepository;

@SpringBootTest
@ActiveProfiles("test")
class SampleDataGeneratorTest {

    @Autowired
    private SampleDataGenerator sampleDataGenerator;

    @Autowired
    private CallRecordRepository callRecordRepository;

    @Test
    @DisplayName("Should generate 500+ simulated calls with consistent events and support failure injection")
    void shouldSeed500PlusCallsAndInjectScenario() {
        long initialCount = callRecordRepository.count();

        SimulationResultResponse seedResult = sampleDataGenerator.seedSimulatedData(505);
        assertThat(seedResult.getCallsGenerated()).isEqualTo(505);
        assertThat(seedResult.getEventsGenerated()).isGreaterThan(1500);
        assertThat(seedResult.getFailuresDetected()).isGreaterThan(50);
        assertThat(seedResult.getRcaReportsGenerated()).isEqualTo(12);
        assertThat(callRecordRepository.count()).isEqualTo(initialCount + 505);

        SimulateFailureRequest req = new SimulateFailureRequest();
        req.setScenario("ASR_MISMATCH");
        req.setAgentId("AGENT-FLIGHT-01");
        req.setLanguage("en-IN");
        req.setAutoRunDetection(true);
        req.setAutoGenerateRca(true);

        SimulationResultResponse injected = sampleDataGenerator.injectFailureScenario(req);
        assertThat(injected.getInjectedCall()).isNotNull();
        assertThat(injected.getInjectedCall().isSimulated()).isTrue();
        assertThat(injected.getDetectedFailures()).isNotEmpty();
        assertThat(injected.getGeneratedRcaReport()).isNotNull();
        assertThat(injected.getGeneratedRcaReport().getAffectedComponent().name()).isEqualTo("ASR");
    }
}
