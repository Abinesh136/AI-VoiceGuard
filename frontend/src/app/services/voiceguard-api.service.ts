import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import {
  AgentCallStat,
  AnalyticsSummary,
  AuthUser,
  CallEventDto,
  CallRecordDto,
  ComponentBreakdown,
  FailureDto,
  InvestigationNoteDto,
  LatencyAnalytics,
  LiveTurnResponseDto,
  PagedResponse,
  RcaReportDto,
  SimulationResult,
  SystemHealth,
  TrendsResponse,
  WebhookDto,
  WebhookSummary,
} from '../models/voiceguard.models';

@Injectable({ providedIn: 'root' })
export class VoiceGuardApiService {
  constructor(private readonly http: HttpClient) {}

  getCurrentUser(): Observable<AuthUser> {
    return this.http.get<AuthUser>('/api/auth/me');
  }

  getSystemHealth(): Observable<SystemHealth> {
    return this.http.get<SystemHealth>('/api/system/health');
  }

  // Analytics (Module 4)
  getSummary(): Observable<AnalyticsSummary> {
    return this.http.get<AnalyticsSummary>('/api/analytics/summary');
  }

  getComponents(): Observable<ComponentBreakdown> {
    return this.http.get<ComponentBreakdown>('/api/analytics/components');
  }

  getTrends(): Observable<TrendsResponse> {
    return this.http.get<TrendsResponse>('/api/analytics/trends');
  }

  getAgents(): Observable<AgentCallStat[]> {
    return this.http.get<AgentCallStat[]>('/api/analytics/agents');
  }

  getLatency(): Observable<LatencyAnalytics> {
    return this.http.get<LatencyAnalytics>('/api/analytics/latency');
  }

  // Calls & Events (Modules 1 & 2)
  getCalls(filters: {
    status?: string;
    agentId?: string;
    search?: string;
    page?: number;
    size?: number;
  }): Observable<PagedResponse<CallRecordDto>> {
    let params = new HttpParams()
      .set('page', String(filters.page ?? 0))
      .set('size', String(filters.size ?? 12));
    if (filters.status) params = params.set('status', filters.status);
    if (filters.agentId) params = params.set('agentId', filters.agentId);
    if (filters.search) params = params.set('search', filters.search);
    return this.http.get<PagedResponse<CallRecordDto>>('/api/calls', { params });
  }

  getCallById(callId: string): Observable<CallRecordDto> {
    return this.http.get<CallRecordDto>(`/api/calls/${encodeURIComponent(callId)}`);
  }

  getCallEvents(callId: string): Observable<CallEventDto[]> {
    return this.http.get<CallEventDto[]>(`/api/events/call/${encodeURIComponent(callId)}`);
  }

  // Failure Detection (Module 3)
  detectFailures(callId: string): Observable<FailureDto[]> {
    return this.http.post<FailureDto[]>(`/api/failures/detect/${encodeURIComponent(callId)}`, {});
  }

  // RCA & PDF Export (Modules 5 & 7)
  analyzeCall(callId: string): Observable<RcaReportDto> {
    return this.http.post<RcaReportDto>(`/api/rca/analyze/${encodeURIComponent(callId)}`, {});
  }

  getRcaReports(filters: {
    status?: string;
    search?: string;
    page?: number;
    size?: number;
  }): Observable<PagedResponse<RcaReportDto>> {
    let params = new HttpParams()
      .set('page', String(filters.page ?? 0))
      .set('size', String(filters.size ?? 10));
    if (filters.status) params = params.set('status', filters.status);
    if (filters.search) params = params.set('search', filters.search);
    return this.http.get<PagedResponse<RcaReportDto>>('/api/rca/reports', { params });
  }

  updateRcaStatus(
    reportId: string,
    payload: {
      resolutionStatus: string;
      verifiedRootCause?: string;
      verificationResults?: string;
    }
  ): Observable<RcaReportDto> {
    return this.http.put<RcaReportDto>(
      `/api/rca/reports/${encodeURIComponent(reportId)}/status`,
      payload
    );
  }

  addRcaNote(
    reportId: string,
    payload: { author: string; noteContent: string; verificationNote: boolean }
  ): Observable<InvestigationNoteDto> {
    return this.http.post<InvestigationNoteDto>(
      `/api/rca/reports/${encodeURIComponent(reportId)}/notes`,
      payload
    );
  }

  downloadRcaPdf(reportId: string): Observable<Blob> {
    return this.http.get(`/api/rca/reports/${encodeURIComponent(reportId)}/pdf`, {
      responseType: 'blob',
    });
  }

  // Webhooks (Module 6)
  getWebhooks(page = 0, size = 12, failedOnly = false): Observable<PagedResponse<WebhookDto>> {
    const params = new HttpParams().set('page', String(page)).set('size', String(size));
    const url = failedOnly ? '/api/webhooks/failed' : '/api/webhooks';
    return this.http.get<PagedResponse<WebhookDto>>(url, { params });
  }

  getWebhookSummary(): Observable<WebhookSummary> {
    return this.http.get<WebhookSummary>('/api/webhooks/summary');
  }

  retryWebhook(webhookId: string, simulateSuccess = true): Observable<WebhookDto> {
    const params = new HttpParams().set('simulateSuccess', String(simulateSuccess));
    return this.http.post<WebhookDto>(
      `/api/webhooks/${encodeURIComponent(webhookId)}/retry`,
      {},
      { params }
    );
  }

  // Simulation (ADMIN)
  seedCalls(count = 520): Observable<SimulationResult> {
    const params = new HttpParams().set('count', String(count));
    return this.http.post<SimulationResult>('/api/simulation/seed', {}, { params });
  }

  injectFailure(payload: {
    scenario: string;
    agentId: string;
    language: string;
    autoRunDetection: boolean;
    autoGenerateRca: boolean;
  }): Observable<SimulationResult> {
    return this.http.post<SimulationResult>('/api/simulation/inject-failure', payload);
  }

  // Live Call Handling & Speech Processing
  getActiveLiveCalls(): Observable<CallRecordDto[]> {
    return this.http.get<CallRecordDto[]>('/api/live-calls/active');
  }

  startLiveCall(payload: {
    agentId: string;
    language: string;
    customerRef?: string;
    simulated?: boolean;
  }): Observable<CallRecordDto> {
    return this.http.post<CallRecordDto>('/api/live-calls/start', payload);
  }

  sendLiveUtterance(
    callId: string,
    payload: {
      spokenText: string;
      referenceTranscript?: string;
      asrConfidence?: number;
      audioSnrDb?: number;
      audioDurationMs?: number;
      faultProfile?: string;
      autoRunRca?: boolean;
    }
  ): Observable<LiveTurnResponseDto> {
    return this.http.post<LiveTurnResponseDto>(
      `/api/live-calls/${encodeURIComponent(callId)}/utterance`,
      payload
    );
  }

  endLiveCall(
    callId: string,
    payload: {
      dropped?: boolean;
      disconnectReason?: string;
      triggerWebhook?: boolean;
      simulateWebhookFailure?: boolean;
    }
  ): Observable<LiveTurnResponseDto> {
    return this.http.post<LiveTurnResponseDto>(
      `/api/live-calls/${encodeURIComponent(callId)}/end`,
      payload
    );
  }
}
