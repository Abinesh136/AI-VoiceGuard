import { Injectable, NgZone } from '@angular/core';
import { BehaviorSubject, Subject } from 'rxjs';
import { CallEventDto, FailureDto, RcaReportDto } from '../models/voiceguard.models';

export type StreamStatus = 'connected' | 'connecting' | 'disconnected';

const MAX_BUFFERED_EVENTS = 100;
const MAX_BUFFERED_ALERTS = 30;

/**
 * Service for handling real-time Server-Sent Events (SSE) from the backend.
 * Streams pipeline call events, automated failure alerts, and live RCA hypotheses
 * across dashboard tabs.
 */
@Injectable({
  providedIn: 'root',
})
export class StreamService {
  private eventSource: EventSource | null = null;
  private reconnectTimer: ReturnType<typeof setTimeout> | null = null;
  private manualDisconnect = false;

  private readonly eventSubject = new Subject<CallEventDto>();
  private readonly recentEventsSubject = new BehaviorSubject<CallEventDto[]>([]);
  private readonly recentFailuresSubject = new BehaviorSubject<FailureDto[]>([]);
  private readonly recentRcasSubject = new BehaviorSubject<RcaReportDto[]>([]);
  private readonly statusSubject = new BehaviorSubject<StreamStatus>('disconnected');

  readonly events$ = this.eventSubject.asObservable();
  readonly recentEvents$ = this.recentEventsSubject.asObservable();
  readonly recentFailures$ = this.recentFailuresSubject.asObservable();
  readonly recentRcas$ = this.recentRcasSubject.asObservable();
  readonly status$ = this.statusSubject.asObservable();

  constructor(private readonly zone: NgZone) {}

  connect(): void {
    this.manualDisconnect = false;
    if (this.eventSource && this.eventSource.readyState !== EventSource.CLOSED) {
      return;
    }

    this.clearReconnectTimer();
    this.statusSubject.next('connecting');

    const url = '/api/stream/events';
    const source = new EventSource(url);
    this.eventSource = source;

    source.onopen = () => {
      this.zone.run(() => {
        this.statusSubject.next('connected');
      });
    };

    source.addEventListener('connect', () => {
      this.zone.run(() => {
        this.statusSubject.next('connected');
      });
    });

    source.addEventListener('call-event', (event: MessageEvent) => {
      this.zone.run(() => {
        try {
          const data = JSON.parse(event.data) as CallEventDto;
          this.eventSubject.next(data);
          const current = this.recentEventsSubject.value;
          if (!current.some((e) => e.eventId === data.eventId)) {
            this.recentEventsSubject.next([data, ...current].slice(0, MAX_BUFFERED_EVENTS));
          }
        } catch (e) {
          console.error('Failed to parse live call-event data', e);
        }
      });
    });

    source.addEventListener('failure-alert', (event: MessageEvent) => {
      this.zone.run(() => {
        try {
          const data = JSON.parse(event.data) as FailureDto;
          const current = this.recentFailuresSubject.value;
          if (!current.some((f) => f.failureId === data.failureId)) {
            this.recentFailuresSubject.next([data, ...current].slice(0, MAX_BUFFERED_ALERTS));
          }
        } catch (e) {
          console.error('Failed to parse live failure-alert data', e);
        }
      });
    });

    source.addEventListener('rca-alert', (event: MessageEvent) => {
      this.zone.run(() => {
        try {
          const data = JSON.parse(event.data) as RcaReportDto;
          const current = this.recentRcasSubject.value;
          if (!current.some((r) => r.reportId === data.reportId)) {
            this.recentRcasSubject.next([data, ...current].slice(0, MAX_BUFFERED_ALERTS));
          }
        } catch (e) {
          console.error('Failed to parse live rca-alert data', e);
        }
      });
    });

    source.onerror = () => {
      this.zone.run(() => {
        this.closeEventSource();
        this.statusSubject.next('disconnected');
        if (!this.manualDisconnect) {
          this.clearReconnectTimer();
          this.reconnectTimer = setTimeout(() => this.connect(), 5000);
        }
      });
    };
  }

  reconnect(): void {
    this.clearReconnectTimer();
    this.closeEventSource();
    this.connect();
  }

  disconnect(): void {
    this.manualDisconnect = true;
    this.clearReconnectTimer();
    this.closeEventSource();
    this.statusSubject.next('disconnected');
  }

  clearEvents(): void {
    this.recentEventsSubject.next([]);
    this.recentFailuresSubject.next([]);
    this.recentRcasSubject.next([]);
  }

  private closeEventSource(): void {
    if (this.eventSource) {
      this.eventSource.close();
      this.eventSource = null;
    }
  }

  private clearReconnectTimer(): void {
    if (this.reconnectTimer !== null) {
      clearTimeout(this.reconnectTimer);
      this.reconnectTimer = null;
    }
  }
}
