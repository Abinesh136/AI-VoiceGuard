import { CommonModule } from '@angular/common';
import { Component, EventEmitter, OnDestroy, OnInit, Output } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Subscription } from 'rxjs';
import { CallEventDto, FailureDto, RcaReportDto } from '../models/voiceguard.models';
import { StreamService, StreamStatus } from '../services/stream.service';

/**
 * Component for Phase 2: Live Observability Dashboard.
 * Displays real-time call telemetry events streamed via Server-Sent Events (SSE).
 */
@Component({
  selector: 'app-live-stream-tab',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <div class="card live-stream-card">
      <div class="card-header stream-header">
        <div class="stream-title-group">
          <span
            class="status-dot"
            [class.status-active]="connectionStatus === 'connected'"
            [class.status-warning]="connectionStatus === 'connecting'"
            [class.status-error]="connectionStatus === 'disconnected'"
            [title]="'Stream status: ' + connectionStatus"
          ></span>
          <div>
            <h3 class="card-title">Live Telemetry Stream (SSE)</h3>
            <div class="stream-subtitle">
              Status: <strong>{{ connectionStatus | uppercase }}</strong>
              @if (paused) {
                · <span class="paused-tag">PAUSED</span>
              }
            </div>
          </div>
          <span class="badge badge-info">{{ filteredEvents.length }} / {{ liveEvents.length }} Events</span>
          @if (liveFailures.length > 0) {
            <span class="badge badge-danger">{{ liveFailures.length }} Failure Alerts</span>
          }
          @if (liveRcas.length > 0) {
            <span class="badge badge-purple">{{ liveRcas.length }} Live RCAs</span>
          }
        </div>

        <div class="toolbar">
          <select class="select" name="componentFilter" [(ngModel)]="componentFilter">
            <option value="ALL">All Components</option>
            <option value="ASR">ASR</option>
            <option value="LLM">LLM</option>
            <option value="TTS">TTS</option>
            <option value="TELEPHONY">TELEPHONY</option>
            <option value="WEBHOOK">WEBHOOK</option>
          </select>

          <select class="select" name="statusFilter" [(ngModel)]="statusFilter">
            <option value="ALL">All Statuses</option>
            <option value="SUCCESS">SUCCESS</option>
            <option value="WARNING">WARNING</option>
            <option value="ERROR">ERROR</option>
            <option value="TIMEOUT">TIMEOUT</option>
          </select>

          <button class="btn btn-secondary" (click)="togglePause()">
            {{ paused ? 'Resume Feed' : 'Pause Feed' }}
          </button>

          <button
            class="btn btn-secondary"
            (click)="clearEvents()"
            [disabled]="liveEvents.length === 0"
          >
            Clear List
          </button>

          @if (connectionStatus === 'disconnected') {
            <button class="btn btn-primary" (click)="reconnect()">Reconnect</button>
          }
        </div>
      </div>

      @if (liveFailures.length > 0 || liveRcas.length > 0) {
        <div class="alerts-strip">
          @for (rca of liveRcas.slice(0, 3); track rca.reportId) {
            <div class="alert-chip alert-chip-rca" (click)="onEventClick(rca.callId)">
              <span class="badge badge-purple">LIVE RCA · {{ rca.confidenceScore }}%</span>
              <strong class="mono">{{ rca.callId }}</strong>
              <span>{{ rca.affectedComponent }} ({{ rca.failureCategory }}): {{ rca.suspectedRootCause }}</span>
            </div>
          }
          @for (f of liveFailures.slice(0, 3); track f.failureId) {
            <div class="alert-chip alert-chip-fail" (click)="onEventClick(f.callId)">
              <span class="badge badge-danger">{{ f.severity }} · {{ f.component }}</span>
              <strong class="mono">{{ f.callId }}</strong>
              <span>{{ f.errorDescription }}</span>
            </div>
          }
        </div>
      }

      <div class="events-ticker-wrapper">
        @if (filteredEvents.length === 0) {
          <div class="empty-state">
            <div class="empty-badge">SSE</div>
            <p class="empty-title">
              {{
                liveEvents.length === 0
                  ? 'Waiting for live call pipeline events...'
                  : 'No events match the active filters.'
              }}
            </p>
            <p class="empty-hint">
              Use <strong>Inject Simulated Failure Scenario</strong> or
              <strong>Seed Simulated Calls</strong> in the Simulation Lab tab (or POST to
              <code>/api/events</code>) to stream live telemetry here.
            </p>
          </div>
        } @else {
          <div class="events-ticker">
            @for (event of filteredEvents; track event.eventId) {
              <div
                class="event-card"
                [class.event-error]="event.eventStatus === 'ERROR' || event.eventStatus === 'TIMEOUT'"
                [class.event-warning]="event.eventStatus === 'WARNING'"
                (click)="onEventClick(event.callId)"
                title="Click to inspect call in Call Investigation"
              >
                <div class="event-time mono">{{ event.eventTimestamp | date: 'HH:mm:ss.SSS' }}</div>

                <div class="event-id-group">
                  <span class="call-ref mono">{{ event.callId }}</span>
                  <span class="event-ref mono">{{ event.eventId }}</span>
                </div>

                <div>
                  <span class="comp-badge" [class]="'comp-' + event.component.toLowerCase()">
                    {{ event.component }}
                  </span>
                </div>

                <div class="event-details">
                  <div class="event-type-desc">{{ event.eventType }}</div>
                  @if (event.errorCode || event.errorMessage) {
                    <div class="event-error-detail">
                      @if (event.errorCode) {
                        <span class="mono">{{ event.errorCode }}</span>
                      }
                      @if (event.errorMessage) {
                        <span> — {{ event.errorMessage }}</span>
                      }
                    </div>
                  }
                </div>

                <div class="event-metrics">
                  @if (event.latencyMs !== null && event.latencyMs !== undefined) {
                    <span class="latency-pill mono" [class.latency-high]="event.latencyMs > 1500">
                      {{ event.latencyMs }}ms
                    </span>
                  }
                  <span
                    class="badge"
                    [class.badge-success]="event.eventStatus === 'SUCCESS'"
                    [class.badge-warning]="event.eventStatus === 'WARNING'"
                    [class.badge-danger]="event.eventStatus === 'ERROR' || event.eventStatus === 'TIMEOUT'"
                  >
                    {{ event.eventStatus }}
                  </span>
                </div>
              </div>
            }
          </div>
        }
      </div>
    </div>
  `,
  styles: [
    `
      .live-stream-card {
        display: flex;
        flex-direction: column;
        padding: 0;
        overflow: hidden;
      }

      .stream-header {
        padding: 16px 20px;
        margin-bottom: 0;
        border-bottom: 1px solid var(--border);
        background: var(--bg-subtle);
      }

      .stream-title-group {
        display: flex;
        align-items: center;
        gap: 12px;
        flex-wrap: wrap;
      }

      .stream-subtitle {
        font-size: 0.76rem;
        color: var(--text-muted);
        margin-top: 2px;
      }

      .paused-tag {
        color: var(--warning);
        font-weight: 700;
      }

      .status-dot {
        width: 11px;
        height: 11px;
        border-radius: 50%;
        background: var(--text-muted);
        flex-shrink: 0;
      }

      .status-active {
        background: var(--success);
        box-shadow: 0 0 0 4px var(--success-soft);
      }

      .status-warning {
        background: var(--warning);
        box-shadow: 0 0 0 4px var(--warning-soft);
        animation: pulse 1.2s infinite;
      }

      .status-error {
        background: var(--danger);
        box-shadow: 0 0 0 4px var(--danger-soft);
      }

      @keyframes pulse {
        0% {
          opacity: 0.45;
        }
        50% {
          opacity: 1;
        }
        100% {
          opacity: 0.45;
        }
      }

      .events-ticker-wrapper {
        padding: 16px 20px;
        max-height: 68vh;
        overflow-y: auto;
      }

      .alerts-strip {
        padding: 10px 20px;
        border-bottom: 1px solid var(--border);
        background: var(--bg-surface);
        display: flex;
        flex-direction: column;
        gap: 6px;
      }

      .alert-chip {
        display: flex;
        align-items: center;
        gap: 10px;
        flex-wrap: wrap;
        padding: 7px 11px;
        border-radius: 8px;
        font-size: 0.8rem;
        cursor: pointer;
        border: 1px solid var(--border);
      }

      .alert-chip-rca {
        background: var(--purple-soft);
        border-color: #ddd6fe;
      }

      .alert-chip-fail {
        background: var(--danger-soft);
        border-color: #fecaca;
      }

      .events-ticker {
        display: flex;
        flex-direction: column;
        gap: 8px;
      }

      .event-card {
        display: grid;
        grid-template-columns: 96px 175px 96px 1fr 165px;
        gap: 12px;
        align-items: center;
        padding: 11px 14px;
        background: var(--bg-surface);
        border: 1px solid var(--border);
        border-left: 4px solid var(--accent);
        border-radius: 8px;
        font-size: 0.84rem;
        transition: border-color 0.15s, background 0.15s, transform 0.15s;
        cursor: pointer;
      }

      .event-card:hover {
        border-color: var(--accent);
        background: var(--accent-soft);
        transform: translateX(2px);
      }

      .event-error {
        border-left-color: var(--danger);
        background: var(--danger-soft);
      }

      .event-warning {
        border-left-color: var(--warning);
        background: var(--warning-soft);
      }

      .event-time {
        color: var(--text-muted);
        font-size: 0.78rem;
      }

      .event-id-group {
        display: flex;
        flex-direction: column;
        gap: 2px;
        min-width: 0;
      }

      .call-ref {
        font-weight: 700;
        color: var(--accent);
        font-size: 0.78rem;
        overflow: hidden;
        text-overflow: ellipsis;
      }

      .event-ref {
        font-size: 0.7rem;
        color: var(--text-muted);
        overflow: hidden;
        text-overflow: ellipsis;
      }

      .comp-badge {
        display: inline-block;
        padding: 3px 8px;
        border-radius: 6px;
        font-size: 0.72rem;
        font-weight: 700;
        letter-spacing: 0.02em;
      }

      .comp-asr {
        background: #fce7f3;
        color: #be185d;
      }

      .comp-llm {
        background: var(--accent-soft);
        color: var(--accent);
      }

      .comp-tts {
        background: var(--purple-soft);
        color: var(--purple);
      }

      .comp-telephony {
        background: var(--warning-soft);
        color: var(--warning);
      }

      .comp-webhook {
        background: var(--success-soft);
        color: var(--success);
      }

      .event-details {
        min-width: 0;
      }

      .event-type-desc {
        font-weight: 600;
        color: var(--text-primary);
      }

      .event-error-detail {
        font-size: 0.76rem;
        color: var(--danger);
        margin-top: 2px;
        overflow: hidden;
        text-overflow: ellipsis;
      }

      .event-metrics {
        display: flex;
        justify-content: flex-end;
        gap: 10px;
        align-items: center;
      }

      .latency-pill {
        font-size: 0.76rem;
        color: var(--text-secondary);
      }

      .latency-high {
        color: var(--warning);
        font-weight: 700;
      }

      .empty-state {
        display: flex;
        flex-direction: column;
        align-items: center;
        justify-content: center;
        padding: 64px 20px;
        text-align: center;
      }

      .empty-badge {
        width: 52px;
        height: 52px;
        border-radius: 14px;
        background: var(--accent-soft);
        color: var(--accent);
        display: flex;
        align-items: center;
        justify-content: center;
        font-weight: 700;
        font-size: 0.95rem;
        margin-bottom: 14px;
      }

      .empty-title {
        margin: 0 0 6px;
        font-weight: 600;
        color: var(--text-primary);
      }

      .empty-hint {
        margin: 0;
        font-size: 0.82rem;
        color: var(--text-muted);
        max-width: 520px;
      }

      @media (max-width: 900px) {
        .event-card {
          grid-template-columns: 1fr;
          gap: 6px;
        }
        .event-metrics {
          justify-content: flex-start;
        }
      }
    `,
  ],
})
export class LiveStreamTabComponent implements OnInit, OnDestroy {
  @Output() selectCall = new EventEmitter<string>();

  liveEvents: CallEventDto[] = [];
  liveFailures: FailureDto[] = [];
  liveRcas: RcaReportDto[] = [];
  connectionStatus: StreamStatus = 'disconnected';
  componentFilter = 'ALL';
  statusFilter = 'ALL';
  paused = false;

  private pendingEvents: CallEventDto[] | null = null;
  private readonly subscriptions = new Subscription();

  constructor(private readonly streamService: StreamService) {}

  get filteredEvents(): CallEventDto[] {
    return this.liveEvents.filter((event) => {
      const compOk = this.componentFilter === 'ALL' || event.component === this.componentFilter;
      const statusOk = this.statusFilter === 'ALL' || event.eventStatus === this.statusFilter;
      return compOk && statusOk;
    });
  }

  ngOnInit(): void {
    this.streamService.connect();

    this.subscriptions.add(
      this.streamService.recentEvents$.subscribe((events) => {
        if (this.paused) {
          this.pendingEvents = events;
        } else {
          this.liveEvents = events;
        }
      })
    );

    this.subscriptions.add(
      this.streamService.recentFailures$.subscribe((failures) => {
        if (!this.paused) {
          this.liveFailures = failures;
        }
      })
    );

    this.subscriptions.add(
      this.streamService.recentRcas$.subscribe((rcas) => {
        if (!this.paused) {
          this.liveRcas = rcas;
        }
      })
    );

    this.subscriptions.add(
      this.streamService.status$.subscribe((status) => {
        this.connectionStatus = status;
      })
    );
  }

  ngOnDestroy(): void {
    this.subscriptions.unsubscribe();
  }

  togglePause(): void {
    this.paused = !this.paused;
    if (!this.paused && this.pendingEvents !== null) {
      this.liveEvents = this.pendingEvents;
      this.pendingEvents = null;
    }
  }

  clearEvents(): void {
    this.streamService.clearEvents();
    this.liveEvents = [];
    this.liveFailures = [];
    this.liveRcas = [];
    this.pendingEvents = null;
  }

  reconnect(): void {
    this.streamService.reconnect();
  }

  onEventClick(callId: string): void {
    this.selectCall.emit(callId);
  }
}
