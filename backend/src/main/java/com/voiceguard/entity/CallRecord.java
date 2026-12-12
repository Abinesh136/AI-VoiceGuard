package com.voiceguard.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.voiceguard.enums.CallStatus;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

/**
 * JPA entity representing a simulated Voice AI phone call stored in the calls table.
 */
@Entity
@Table(
    name = "calls",
    indexes = {
        @Index(name = "idx_calls_status", columnList = "call_status"),
        @Index(name = "idx_calls_agent_id", columnList = "agent_id"),
        @Index(name = "idx_calls_language", columnList = "language"),
        @Index(name = "idx_calls_start_time", columnList = "call_start_time"),
        @Index(name = "idx_calls_latency", columnList = "total_latency_ms")
    }
)
public class CallRecord extends BaseAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "call_id", nullable = false, unique = true, length = 64)
    private String callId;

    @Column(name = "agent_id", nullable = false, length = 64)
    private String agentId;

    @Column(name = "customer_ref", nullable = false, length = 64)
    private String customerRef;

    @Enumerated(EnumType.STRING)
    @Column(name = "call_status", nullable = false, length = 32)
    private CallStatus callStatus;

    @Column(name = "language", nullable = false, length = 32)
    private String language;

    @Column(name = "duration_seconds", nullable = false)
    private Integer durationSeconds;

    @Column(name = "total_latency_ms", nullable = false)
    private Long totalLatencyMs;

    @Column(name = "call_cost", nullable = false, precision = 10, scale = 4)
    private BigDecimal callCost;

    @Column(name = "call_start_time", nullable = false)
    private LocalDateTime callStartTime;

    @Column(name = "call_end_time")
    private LocalDateTime callEndTime;

    @Column(name = "failure_reason", length = 500)
    private String failureReason;

    @Column(name = "reference_transcript", columnDefinition = "TEXT")
    private String referenceTranscript;

    @Column(name = "asr_transcript", columnDefinition = "TEXT")
    private String asrTranscript;

    @Column(name = "llm_response", columnDefinition = "TEXT")
    private String llmResponse;

    @Column(name = "asr_confidence")
    private Double asrConfidence;

    @Column(name = "word_error_rate")
    private Double wordErrorRate;

    @Column(name = "audio_snr_db")
    private Double audioSnrDb;

    @Column(name = "detected_intent", length = 64)
    private String detectedIntent;

    @Column(name = "is_simulated", nullable = false)
    private boolean simulated = true;

    @OneToMany(mappedBy = "callRecord", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<CallEvent> events = new ArrayList<>();

    @OneToMany(mappedBy = "callRecord", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<WebhookLog> webhookLogs = new ArrayList<>();

    @OneToMany(mappedBy = "callRecord", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<FailureRecord> failures = new ArrayList<>();

    @OneToMany(mappedBy = "callRecord", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<RcaReport> rcaReports = new ArrayList<>();

    public CallRecord() {
    }

    public void addEvent(CallEvent event) {
        events.add(event);
        event.setCallRecord(this);
    }

    public void addWebhookLog(WebhookLog webhookLog) {
        webhookLogs.add(webhookLog);
        webhookLog.setCallRecord(this);
    }

    public void addFailure(FailureRecord failure) {
        failures.add(failure);
        failure.setCallRecord(this);
    }

    public void addRcaReport(RcaReport rcaReport) {
        rcaReports.add(rcaReport);
        rcaReport.setCallRecord(this);
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getCallId() {
        return callId;
    }

    public void setCallId(String callId) {
        this.callId = callId;
    }

    public String getAgentId() {
        return agentId;
    }

    public void setAgentId(String agentId) {
        this.agentId = agentId;
    }

    public String getCustomerRef() {
        return customerRef;
    }

    public void setCustomerRef(String customerRef) {
        this.customerRef = customerRef;
    }

    public CallStatus getCallStatus() {
        return callStatus;
    }

    public void setCallStatus(CallStatus callStatus) {
        this.callStatus = callStatus;
    }

    public String getLanguage() {
        return language;
    }

    public void setLanguage(String language) {
        this.language = language;
    }

    public Integer getDurationSeconds() {
        return durationSeconds;
    }

    public void setDurationSeconds(Integer durationSeconds) {
        this.durationSeconds = durationSeconds;
    }

    public Long getTotalLatencyMs() {
        return totalLatencyMs;
    }

    public void setTotalLatencyMs(Long totalLatencyMs) {
        this.totalLatencyMs = totalLatencyMs;
    }

    public BigDecimal getCallCost() {
        return callCost;
    }

    public void setCallCost(BigDecimal callCost) {
        this.callCost = callCost;
    }

    public LocalDateTime getCallStartTime() {
        return callStartTime;
    }

    public void setCallStartTime(LocalDateTime callStartTime) {
        this.callStartTime = callStartTime;
    }

    public LocalDateTime getCallEndTime() {
        return callEndTime;
    }

    public void setCallEndTime(LocalDateTime callEndTime) {
        this.callEndTime = callEndTime;
    }

    public String getFailureReason() {
        return failureReason;
    }

    public void setFailureReason(String failureReason) {
        this.failureReason = failureReason;
    }

    public String getReferenceTranscript() {
        return referenceTranscript;
    }

    public void setReferenceTranscript(String referenceTranscript) {
        this.referenceTranscript = referenceTranscript;
    }

    public String getAsrTranscript() {
        return asrTranscript;
    }

    public void setAsrTranscript(String asrTranscript) {
        this.asrTranscript = asrTranscript;
    }

    public String getLlmResponse() {
        return llmResponse;
    }

    public void setLlmResponse(String llmResponse) {
        this.llmResponse = llmResponse;
    }

    public Double getAsrConfidence() {
        return asrConfidence;
    }

    public void setAsrConfidence(Double asrConfidence) {
        this.asrConfidence = asrConfidence;
    }

    public Double getWordErrorRate() {
        return wordErrorRate;
    }

    public void setWordErrorRate(Double wordErrorRate) {
        this.wordErrorRate = wordErrorRate;
    }

    public Double getAudioSnrDb() {
        return audioSnrDb;
    }

    public void setAudioSnrDb(Double audioSnrDb) {
        this.audioSnrDb = audioSnrDb;
    }

    public String getDetectedIntent() {
        return detectedIntent;
    }

    public void setDetectedIntent(String detectedIntent) {
        this.detectedIntent = detectedIntent;
    }

    public boolean isSimulated() {
        return simulated;
    }

    public void setSimulated(boolean simulated) {
        this.simulated = simulated;
    }

    public List<CallEvent> getEvents() {
        return events;
    }

    public void setEvents(List<CallEvent> events) {
        this.events = events;
    }

    public List<WebhookLog> getWebhookLogs() {
        return webhookLogs;
    }

    public void setWebhookLogs(List<WebhookLog> webhookLogs) {
        this.webhookLogs = webhookLogs;
    }

    public List<FailureRecord> getFailures() {
        return failures;
    }

    public void setFailures(List<FailureRecord> failures) {
        this.failures = failures;
    }

    public List<RcaReport> getRcaReports() {
        return rcaReports;
    }

    public void setRcaReports(List<RcaReport> rcaReports) {
        this.rcaReports = rcaReports;
    }
}
