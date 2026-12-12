import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import {
  CallSession,
  CallTranscript,
  CodCollection,
  DeliveryOrder,
  EnrichedCall,
  EnrichedOrder,
  EscalationAlert,
  InboundTicket,
  OpsOverview,
  QuickMessage,
  QuickPhrase,
  SupportedLanguage,
  User
} from './models';

@Injectable({ providedIn: 'root' })
export class ApiService {
  private http = inject(HttpClient);
  readonly baseUrl = 'http://localhost:8080/api';

  getLanguages(): Observable<SupportedLanguage[]> {
    return this.http.get<SupportedLanguage[]>(`${this.baseUrl}/languages`);
  }

  getUsers(role?: string): Observable<User[]> {
    const q = role ? `?role=${role}` : '';
    return this.http.get<User[]>(`${this.baseUrl}/users${q}`);
  }

  updateUserLanguage(userId: number, preferredLanguage: string, autoDetectEnabled: boolean): Observable<User> {
    return this.http.patch<User>(`${this.baseUrl}/users/${userId}/language`, {
      preferredLanguage,
      autoDetectEnabled
    });
  }

  getQuickPhrases(role: 'CUSTOMER' | 'PARTNER', language: string): Observable<QuickPhrase[]> {
    return this.http.get<QuickPhrase[]>(`${this.baseUrl}/quick-phrases?role=${role}&language=${language}`);
  }

  translateBatch(
    targetLanguage: string,
    items: Array<{ id: number; text: string; sourceLanguage: string }>
  ): Observable<Array<{ id: number; targetLanguage: string; translatedText: string }>> {
    return this.http.post<Array<{ id: number; targetLanguage: string; translatedText: string }>>(
      `${this.baseUrl}/translate/batch`,
      { targetLanguage, items }
    );
  }

  getOrders(): Observable<EnrichedOrder[]> {
    return this.http.get<EnrichedOrder[]>(`${this.baseUrl}/orders`);
  }

  createOrder(payload: Partial<DeliveryOrder> & { customerId?: number }): Observable<EnrichedOrder> {
    return this.http.post<EnrichedOrder>(`${this.baseUrl}/orders`, payload);
  }

  updateOrderStatus(orderId: number, status: string): Observable<DeliveryOrder> {
    return this.http.patch<DeliveryOrder>(`${this.baseUrl}/orders/${orderId}/status`, { status });
  }

  getQuickMessages(orderId: number): Observable<QuickMessage[]> {
    return this.http.get<QuickMessage[]>(`${this.baseUrl}/orders/${orderId}/quick-messages`);
  }

  sendQuickMessage(orderId: number, payload: {
    senderRole: string;
    senderName: string;
    sourceLanguage: string;
    targetLanguage: string;
    text: string;
    autoDetect: boolean;
  }): Observable<QuickMessage> {
    return this.http.post<QuickMessage>(`${this.baseUrl}/orders/${orderId}/quick-messages`, payload);
  }

  // Calls & Real-Time Translation
  getCalls(orderId?: number): Observable<EnrichedCall[]> {
    const q = orderId ? `?orderId=${orderId}` : '';
    return this.http.get<EnrichedCall[]>(`${this.baseUrl}/calls${q}`);
  }

  getCallTranscripts(sessionCode: string): Observable<CallTranscript[]> {
    return this.http.get<CallTranscript[]>(`${this.baseUrl}/calls/${sessionCode}/transcripts`);
  }

  startCall(payload: {
    orderId: number;
    customerLanguage: string;
    partnerLanguage: string;
    autoDetectEnabled: boolean;
  }): Observable<CallSession> {
    return this.http.post<CallSession>(`${this.baseUrl}/calls/start`, payload);
  }

  sendUtterance(sessionCode: string, payload: {
    speakerRole: 'CUSTOMER' | 'PARTNER';
    speakerName: string;
    text: string;
    sourceLanguage?: string;
    targetLanguage?: string;
    autoDetect?: boolean;
  }): Observable<any> {
    return this.http.post<any>(`${this.baseUrl}/calls/${sessionCode}/utterance`, payload);
  }

  updateCallLanguages(sessionCode: string, payload: {
    customerLanguage?: string;
    partnerLanguage?: string;
    autoDetectEnabled?: boolean;
  }): Observable<CallSession> {
    return this.http.patch<CallSession>(`${this.baseUrl}/calls/${sessionCode}/languages`, payload);
  }

  endCall(sessionCode: string): Observable<{ session: CallSession; transcripts: CallTranscript[] }> {
    return this.http.post<{ session: CallSession; transcripts: CallTranscript[] }>(`${this.baseUrl}/calls/${sessionCode}/end`, {});
  }

  // ConvoZen Ops Console (3 Reference Test Cases)
  getOpsOverview(): Observable<OpsOverview> {
    return this.http.get<OpsOverview>(`${this.baseUrl}/ops/overview`);
  }

  handoffEscalation(alertId: number, supervisor = 'Ananya Patel (Senior Supervisor)'): Observable<EscalationAlert> {
    return this.http.post<EscalationAlert>(`${this.baseUrl}/ops/escalations/${alertId}/handoff`, { supervisor });
  }

  resolveEscalation(alertId: number): Observable<EscalationAlert> {
    return this.http.post<EscalationAlert>(`${this.baseUrl}/ops/escalations/${alertId}/resolve`, {});
  }

  sendCodUpi(orderId: number): Observable<CodCollection> {
    return this.http.post<CodCollection>(`${this.baseUrl}/ops/collections/${orderId}/upi`, {});
  }

  logCodPtp(orderId: number, ptpTime: string): Observable<CodCollection> {
    return this.http.post<CodCollection>(`${this.baseUrl}/ops/collections/${orderId}/ptp`, { ptpTime });
  }

  markCodPaid(orderId: number, mode = 'UPI'): Observable<CodCollection> {
    return this.http.post<CodCollection>(`${this.baseUrl}/ops/collections/${orderId}/paid`, { mode });
  }

  flagCodDispute(orderId: number, reason: string): Observable<CodCollection> {
    return this.http.post<CodCollection>(`${this.baseUrl}/ops/collections/${orderId}/dispute`, { reason });
  }

  submitInboundQuery(payload: {
    customerName: string;
    orderCode?: string;
    queryText: string;
    preferredLanguage: string;
  }): Observable<InboundTicket> {
    return this.http.post<InboundTicket>(`${this.baseUrl}/ops/inbound/query`, payload);
  }
}
