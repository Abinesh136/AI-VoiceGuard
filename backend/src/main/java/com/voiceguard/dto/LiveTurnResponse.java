package com.voiceguard.dto;

import java.util.List;

import com.voiceguard.speech.SpeechAnalysisResult;

/**
 * Composite response returned after processing a live speech turn or completing a live call.
 */
public class LiveTurnResponse {

    private CallResponse call;
    private SpeechAnalysisResult speechAnalysis;
    private String agentReply;
    private List<CallEventResponse> events;
    private List<FailureResponse> detectedFailures;
    private RcaReportResponse rcaReport;
    private long turnLatencyMs;
    private String faultProfileApplied;

    public LiveTurnResponse() {
    }

    public CallResponse getCall() {
        return call;
    }

    public void setCall(CallResponse call) {
        this.call = call;
    }

    public SpeechAnalysisResult getSpeechAnalysis() {
        return speechAnalysis;
    }

    public void setSpeechAnalysis(SpeechAnalysisResult speechAnalysis) {
        this.speechAnalysis = speechAnalysis;
    }

    public String getAgentReply() {
        return agentReply;
    }

    public void setAgentReply(String agentReply) {
        this.agentReply = agentReply;
    }

    public List<CallEventResponse> getEvents() {
        return events;
    }

    public void setEvents(List<CallEventResponse> events) {
        this.events = events;
    }

    public List<FailureResponse> getDetectedFailures() {
        return detectedFailures;
    }

    public void setDetectedFailures(List<FailureResponse> detectedFailures) {
        this.detectedFailures = detectedFailures;
    }

    public RcaReportResponse getRcaReport() {
        return rcaReport;
    }

    public void setRcaReport(RcaReportResponse rcaReport) {
        this.rcaReport = rcaReport;
    }

    public long getTurnLatencyMs() {
        return turnLatencyMs;
    }

    public void setTurnLatencyMs(long turnLatencyMs) {
        this.turnLatencyMs = turnLatencyMs;
    }

    public String getFaultProfileApplied() {
        return faultProfileApplied;
    }

    public void setFaultProfileApplied(String faultProfileApplied) {
        this.faultProfileApplied = faultProfileApplied;
    }
}
