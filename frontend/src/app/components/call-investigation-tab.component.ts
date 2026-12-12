import { CommonModule } from '@angular/common';
import { Component, EventEmitter, Input, OnChanges, OnInit, Output, SimpleChanges } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { forkJoin } from 'rxjs';
import {
  CallEventDto,
  CallRecordDto,
  PagedResponse,
  RcaReportDto,
} from '../models/voiceguard.models';
import { VoiceGuardApiService } from '../services/voiceguard-api.service';

@Component({
  selector: 'app-call-investigation-tab',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <div class="split-grid">
      <div class="card">
        <div class="card-header">
          <h3 class="card-title">Call Records ({{ callsPage.totalElements }})</h3>
          <form class="toolbar" (ngSubmit)="onSearch()">
            <input
              class="input"
              name="search"
              placeholder="Search Call ID..."
              [(ngModel)]="search"
              style="width: 150px"
            />
            <select
              class="select"
              name="statusFilter"
              [(ngModel)]="statusFilter"
              (ngModelChange)="onFilterChange()"
            >
              <option value="">All Statuses</option>
              <option value="SUCCESS">SUCCESS</option>
              <option value="FAILED">FAILED</option>
              <option value="DROPPED">DROPPED</option>
              <option value="IN_PROGRESS">IN_PROGRESS</option>
            </select>
            <select
              class="select"
              name="agentFilter"
              [(ngModel)]="agentFilter"
              (ngModelChange)="onFilterChange()"
            >
              <option value="">All Agents</option>
              <option value="AGENT-FLIGHT-01">AGENT-FLIGHT-01</option>
              <option value="AGENT-SUPPORT-02">AGENT-SUPPORT-02</option>
              <option value="AGENT-BILLING-03">AGENT-BILLING-03</option>
              <option value="AGENT-ORDERS-04">AGENT-ORDERS-04</option>
              <option value="AGENT-BOOKING-05">AGENT-BOOKING-05</option>
            </select>
            <button type="submit" class="btn btn-secondary">Filter</button>
          </form>
        </div>

        @if (errorMsg) {
          <div class="alert alert-error" style="margin-bottom: 12px">{{ errorMsg }}</div>
        }

        <div class="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Call ID</th>
                <th>Agent</th>
                <th>Lang</th>
                <th>Status</th>
                <th>Latency</th>
                <th>Duration</th>
              </tr>
            </thead>
            <tbody>
              @if (loadingList) {
                <tr>
                  <td colspan="6" style="text-align: center">Loading calls...</td>
                </tr>
              } @else {
                @for (c of callsPage.content; track c.callId) {
                  <tr
                    class="clickable"
                    [class.selected-row]="selectedCall?.callId === c.callId"
                    (click)="inspectCall(c.callId)"
                  >
                    <td class="mono">{{ c.callId }}</td>
                    <td>{{ c.agentId }}</td>
                    <td>{{ c.language }}</td>
                    <td>
                      <span
                        class="badge"
                        [class.badge-success]="c.callStatus === 'SUCCESS'"
                        [class.badge-warning]="c.callStatus === 'DROPPED'"
                        [class.badge-danger]="c.callStatus !== 'SUCCESS' && c.callStatus !== 'DROPPED'"
                      >
                        {{ c.callStatus }}
                      </span>
                    </td>
                    <td>{{ c.totalLatencyMs }} ms</td>
                    <td>{{ c.durationSeconds }}s</td>
                  </tr>
                }
              }
            </tbody>
          </table>
        </div>

        <div class="pagination">
          <span>Page {{ callsPage.page + 1 }} of {{ totalPagesDisplay }}</span>
          <div class="toolbar">
            <button class="btn btn-secondary" [disabled]="page === 0" (click)="prevPage()">
              Previous
            </button>
            <button class="btn btn-secondary" [disabled]="callsPage.last" (click)="nextPage()">
              Next
            </button>
          </div>
        </div>
      </div>

      <div class="card">
        <div class="card-header">
          <h3 class="card-title">Call Investigation Timeline</h3>
          @if (selectedCall) {
            <div class="toolbar">
              <button class="btn btn-secondary" (click)="detectFailures()">Detect Failures</button>
              <button class="btn btn-primary" (click)="runRca()">Run RCA</button>
            </div>
          }
        </div>

        @if (actionMsg) {
          <div class="alert alert-success" style="margin-bottom: 12px">{{ actionMsg }}</div>
        }

        @if (!selectedCall) {
          <p style="color: var(--text-muted); font-size: 0.88rem">
            Select any call on the left to inspect its transcripts, component latencies, error codes, and chronological Voice AI pipeline timeline.
          </p>
        } @else {
          <div style="display: flex; flex-direction: column; gap: 14px">
            <div class="transcript-box">
              <div><strong>Call ID:</strong> <span class="mono">{{ selectedCall.callId }}</span></div>
              <div>
                <strong>Agent:</strong> {{ selectedCall.agentId }} |
                <strong>Language:</strong> {{ selectedCall.language }}
              </div>
              <div>
                <strong>Status:</strong> {{ selectedCall.callStatus }} |
                <strong>Duration:</strong> {{ selectedCall.durationSeconds }}s |
                <strong>Latency:</strong> {{ selectedCall.totalLatencyMs }} ms
              </div>
              <div>
                <strong>Origin:</strong>
                <span class="badge badge-purple">{{ selectedCall.dataOriginLabel }}</span>
              </div>
              @if (
                selectedCall.wordErrorRate !== null && selectedCall.wordErrorRate !== undefined ||
                selectedCall.asrConfidence !== null && selectedCall.asrConfidence !== undefined ||
                selectedCall.audioSnrDb !== null && selectedCall.audioSnrDb !== undefined ||
                selectedCall.detectedIntent
              ) {
                <div style="display: flex; gap: 10px; flex-wrap: wrap; margin-top: 4px">
                  <strong>Speech Telemetry:</strong>
                  @if (selectedCall.wordErrorRate !== null && selectedCall.wordErrorRate !== undefined) {
                    <span class="badge" [class.badge-danger]="selectedCall.wordErrorRate > 0.25" [class.badge-success]="selectedCall.wordErrorRate <= 0.25">
                      WER {{ (selectedCall.wordErrorRate * 100) | number: '1.1-1' }}%
                    </span>
                  }
                  @if (selectedCall.asrConfidence !== null && selectedCall.asrConfidence !== undefined) {
                    <span class="badge" [class.badge-danger]="selectedCall.asrConfidence < 0.65" [class.badge-info]="selectedCall.asrConfidence >= 0.65">
                      Confidence {{ (selectedCall.asrConfidence * 100) | number: '1.0-0' }}%
                    </span>
                  }
                  @if (selectedCall.audioSnrDb !== null && selectedCall.audioSnrDb !== undefined) {
                    <span class="badge badge-info">
                      SNR {{ selectedCall.audioSnrDb | number: '1.1-1' }} dB
                    </span>
                  }
                  @if (selectedCall.detectedIntent) {
                    <span class="badge badge-purple">{{ selectedCall.detectedIntent }}</span>
                  }
                </div>
              }
              @if (selectedCall.failureReason) {
                <div style="color: var(--danger)">
                  <strong>Failure Reason:</strong> {{ selectedCall.failureReason }}
                </div>
              }
            </div>

            @if (selectedCall.referenceTranscript || selectedCall.asrTranscript || selectedCall.llmResponse) {
              <div class="transcript-box">
                <strong>Transcript Comparison</strong>
                <div><strong>Reference Audio:</strong> {{ selectedCall.referenceTranscript || 'N/A' }}</div>
                <div><strong>ASR Transcript:</strong> {{ selectedCall.asrTranscript || 'N/A' }}</div>
                <div><strong>LLM Response:</strong> {{ selectedCall.llmResponse || 'N/A' }}</div>
              </div>
            }

            <div>
              <strong style="display: block; margin-bottom: 8px; font-size: 0.88rem">
                Chronological Component Events ({{ events.length }})
              </strong>
              <div class="timeline">
                @for (ev of events; track ev.eventId) {
                  <div
                    class="timeline-item"
                    [class.error]="ev.eventStatus === 'ERROR' || ev.eventStatus === 'TIMEOUT'"
                    [class.warning]="ev.eventStatus === 'WARNING'"
                    [class.success]="ev.eventStatus === 'SUCCESS'"
                  >
                    <div style="display: flex; justify-content: space-between; font-size: 0.82rem; font-weight: 600">
                      <span>{{ ev.component }} — {{ ev.eventType }}</span>
                      <span>{{ ev.eventStatus }} ({{ ev.latencyMs }} ms)</span>
                    </div>
                    <div style="font-size: 0.76rem; color: var(--text-muted); margin-top: 2px">
                      {{ ev.eventTimestamp }} | <span class="mono">{{ ev.eventId }}</span>
                    </div>
                    @if (ev.errorCode || ev.errorMessage) {
                      <div style="font-size: 0.8rem; color: var(--danger); margin-top: 4px">
                        {{ ev.errorCode ? '[' + ev.errorCode + '] ' : '' }}{{ ev.errorMessage }}
                      </div>
                    }
                  </div>
                } @empty {
                  <div style="font-size: 0.84rem; color: var(--text-muted)">
                    No component events recorded for this call.
                  </div>
                }
              </div>
            </div>
          </div>
        }
      </div>
    </div>
  `,
})
export class CallInvestigationTabComponent implements OnInit, OnChanges {
  @Input() initialCallId = '';
  @Output() rcaGenerated = new EventEmitter<RcaReportDto>();

  callsPage: PagedResponse<CallRecordDto> = {
    content: [],
    page: 0,
    size: 12,
    totalElements: 0,
    totalPages: 0,
    last: true,
  };
  statusFilter = '';
  agentFilter = '';
  search = '';
  page = 0;

  selectedCall: CallRecordDto | null = null;
  events: CallEventDto[] = [];
  loadingList = false;
  actionMsg = '';
  errorMsg = '';

  constructor(private readonly api: VoiceGuardApiService) {}

  get totalPagesDisplay(): number {
    return Math.max(1, this.callsPage.totalPages);
  }

  ngOnInit(): void {
    this.loadCalls();
  }

  ngOnChanges(changes: SimpleChanges): void {
    if (changes['initialCallId'] && this.initialCallId) {
      this.inspectCall(this.initialCallId);
    }
  }

  loadCalls(): void {
    this.loadingList = true;
    this.errorMsg = '';
    this.api
      .getCalls({
        status: this.statusFilter,
        agentId: this.agentFilter,
        search: this.search,
        page: this.page,
        size: 12,
      })
      .subscribe({
        next: (data) => {
          this.callsPage = data;
          this.loadingList = false;
        },
        error: (err) => {
          this.errorMsg = err?.error?.message || err.message || 'Failed to load calls';
          this.loadingList = false;
        },
      });
  }

  onSearch(): void {
    this.page = 0;
    this.loadCalls();
  }

  onFilterChange(): void {
    this.page = 0;
    this.loadCalls();
  }

  prevPage(): void {
    if (this.page > 0) {
      this.page--;
      this.loadCalls();
    }
  }

  nextPage(): void {
    if (!this.callsPage.last) {
      this.page++;
      this.loadCalls();
    }
  }

  inspectCall(callId: string): void {
    this.actionMsg = '';
    this.errorMsg = '';
    forkJoin({
      call: this.api.getCallById(callId),
      events: this.api.getCallEvents(callId),
    }).subscribe({
      next: ({ call, events }) => {
        this.selectedCall = call;
        this.events = events;
      },
      error: (err) => {
        this.errorMsg = err?.error?.message || err.message || 'Failed to inspect call';
      },
    });
  }

  detectFailures(): void {
    if (!this.selectedCall) return;
    this.actionMsg = '';
    this.errorMsg = '';
    this.api.detectFailures(this.selectedCall.callId).subscribe({
      next: (detected) => {
        this.actionMsg = `Failure Detection completed: ${detected.length} failure(s) recorded.`;
      },
      error: (err) => {
        this.errorMsg = err?.error?.message || err.message || 'Failure detection failed';
      },
    });
  }

  runRca(): void {
    if (!this.selectedCall) return;
    this.actionMsg = '';
    this.errorMsg = '';
    this.api.analyzeCall(this.selectedCall.callId).subscribe({
      next: (report) => {
        this.actionMsg = `RCA Report ${report.reportId} generated (Suspected: ${report.failureCategory}, Confidence: ${report.confidenceScore}%).`;
        this.rcaGenerated.emit(report);
      },
      error: (err) => {
        this.errorMsg = err?.error?.message || err.message || 'RCA analysis failed';
      },
    });
  }
}
