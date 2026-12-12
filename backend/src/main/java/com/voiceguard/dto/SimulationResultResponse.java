package com.voiceguard.dto;

import java.util.List;

/**
 * Response DTO returned after seeding simulated calls or injecting a failure scenario.
 */
public class SimulationResultResponse {

    private String scenario;
    private String dataOriginLabel = "SIMULATED_DATA";
    private String message;
    private int callsGenerated;
    private int eventsGenerated;
    private int webhooksGenerated;
    private int failuresDetected;
    private int rcaReportsGenerated;
    private CallResponse injectedCall;
    private List<CallEventResponse> injectedEvents;
    private List<FailureResponse> detectedFailures;
    private RcaReportResponse generatedRcaReport;

    public SimulationResultResponse() {
    }

    public String getScenario() {
        return scenario;
    }

    public void setScenario(String scenario) {
        this.scenario = scenario;
    }

    public String getDataOriginLabel() {
        return dataOriginLabel;
    }

    public void setDataOriginLabel(String dataOriginLabel) {
        this.dataOriginLabel = dataOriginLabel;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public int getCallsGenerated() {
        return callsGenerated;
    }

    public void setCallsGenerated(int callsGenerated) {
        this.callsGenerated = callsGenerated;
    }

    public int getEventsGenerated() {
        return eventsGenerated;
    }

    public void setEventsGenerated(int eventsGenerated) {
        this.eventsGenerated = eventsGenerated;
    }

    public int getWebhooksGenerated() {
        return webhooksGenerated;
    }

    public void setWebhooksGenerated(int webhooksGenerated) {
        this.webhooksGenerated = webhooksGenerated;
    }

    public int getFailuresDetected() {
        return failuresDetected;
    }

    public void setFailuresDetected(int failuresDetected) {
        this.failuresDetected = failuresDetected;
    }

    public int getRcaReportsGenerated() {
        return rcaReportsGenerated;
    }

    public void setRcaReportsGenerated(int rcaReportsGenerated) {
        this.rcaReportsGenerated = rcaReportsGenerated;
    }

    public CallResponse getInjectedCall() {
        return injectedCall;
    }

    public void setInjectedCall(CallResponse injectedCall) {
        this.injectedCall = injectedCall;
    }

    public List<CallEventResponse> getInjectedEvents() {
        return injectedEvents;
    }

    public void setInjectedEvents(List<CallEventResponse> injectedEvents) {
        this.injectedEvents = injectedEvents;
    }

    public List<FailureResponse> getDetectedFailures() {
        return detectedFailures;
    }

    public void setDetectedFailures(List<FailureResponse> detectedFailures) {
        this.detectedFailures = detectedFailures;
    }

    public RcaReportResponse getGeneratedRcaReport() {
        return generatedRcaReport;
    }

    public void setGeneratedRcaReport(RcaReportResponse generatedRcaReport) {
        this.generatedRcaReport = generatedRcaReport;
    }
}
