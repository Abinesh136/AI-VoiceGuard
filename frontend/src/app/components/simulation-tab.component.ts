import { CommonModule } from '@angular/common';
import { Component, EventEmitter, Input, Output } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { SimulationResult } from '../models/voiceguard.models';
import { VoiceGuardApiService } from '../services/voiceguard-api.service';

@Component({
  selector: 'app-simulation-tab',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <div class="split-grid">
      <div class="card">
        <div class="card-header">
          <h3 class="card-title">Failure Simulation Lab (Simulated Data Only)</h3>
          <span class="badge badge-purple">{{ isAdmin ? 'ADMIN ENABLED' : 'ADMIN ONLY' }}</span>
        </div>

        @if (!isAdmin) {
          <div class="alert alert-error" style="margin-bottom: 12px">
            You are signed in as ANALYST. Simulation endpoints require ADMIN privileges (RBAC enforced by Spring Security).
          </div>
        }
        @if (err) {
          <div class="alert alert-error" style="margin-bottom: 12px">{{ err }}</div>
        }

        <form (ngSubmit)="inject()" style="display: flex; flex-direction: column; gap: 12px">
          <label style="font-size: 0.84rem; font-weight: 600">
            Failure Scenario
            <select
              class="select"
              name="scenario"
              style="width: 100%; margin-top: 4px"
              [(ngModel)]="scenario"
            >
              @for (s of scenarios; track s) {
                <option [value]="s">{{ s }}</option>
              }
            </select>
          </label>

          <div style="display: grid; grid-template-columns: 1fr 1fr; gap: 10px">
            <label style="font-size: 0.84rem; font-weight: 600">
              Agent ID
              <input
                class="input"
                name="agentId"
                style="width: 100%; margin-top: 4px"
                [(ngModel)]="agentId"
              />
            </label>
            <label style="font-size: 0.84rem; font-weight: 600">
              Language
              <select
                class="select"
                name="language"
                style="width: 100%; margin-top: 4px"
                [(ngModel)]="language"
              >
                <option value="en-IN">en-IN</option>
                <option value="en-US">en-US</option>
                <option value="hi-IN">hi-IN</option>
                <option value="ta-IN">ta-IN</option>
                <option value="es-ES">es-ES</option>
              </select>
            </label>
          </div>

          <div class="toolbar">
            <label style="font-size: 0.84rem; display: flex; align-items: center; gap: 6px">
              <input type="checkbox" name="autoRunDetection" [(ngModel)]="autoRunDetection" />
              Auto-run Failure Detection
            </label>
            <label style="font-size: 0.84rem; display: flex; align-items: center; gap: 6px">
              <input type="checkbox" name="autoGenerateRca" [(ngModel)]="autoGenerateRca" />
              Auto-generate RCA Report
            </label>
          </div>

          <button type="submit" class="btn btn-primary" [disabled]="busy || !isAdmin">
            Inject Simulated Failure Scenario
          </button>
        </form>

        <hr style="margin: 20px 0; border: none; border-top: 1px solid var(--border)" />

        <div style="display: flex; align-items: center; gap: 10px; flex-wrap: wrap">
          <strong style="font-size: 0.88rem">Batch Dataset Seeder:</strong>
          <input
            type="number"
            class="input"
            name="seedCount"
            min="1"
            max="5000"
            [(ngModel)]="seedCount"
            style="width: 100px"
          />
          <button class="btn btn-secondary" [disabled]="busy || !isAdmin" (click)="seed()">
            Seed Simulated Calls
          </button>
        </div>
      </div>

      <div class="card">
        <div class="card-header">
          <h3 class="card-title">Simulation Output</h3>
        </div>
        @if (!result) {
          <p style="color: var(--text-muted); font-size: 0.88rem">
            Inject a scenario on the left to test VoiceGuard's automated failure detection and evidence-based RCA engine.
          </p>
        } @else {
          <div style="display: flex; flex-direction: column; gap: 10px">
            <div class="alert alert-success">{{ result.message }}</div>
            <div class="transcript-box">
              <div><strong>Scenario:</strong> {{ result.scenario }}</div>
              <div><strong>Calls Generated:</strong> {{ result.callsGenerated }}</div>
              <div><strong>Events Generated:</strong> {{ result.eventsGenerated }}</div>
              <div><strong>Failures Detected:</strong> {{ result.failuresDetected }}</div>
              <div><strong>RCA Reports Generated:</strong> {{ result.rcaReportsGenerated }}</div>
              @if (result.injectedCall) {
                <div style="margin-top: 6px">
                  <button
                    class="btn btn-primary"
                    (click)="inspectCall.emit(result.injectedCall.callId)"
                  >
                    Inspect {{ result.injectedCall.callId }}
                  </button>
                </div>
              }
            </div>
            @if (result.generatedRcaReport) {
              <div class="transcript-box">
                <strong>Generated RCA Hypothesis ({{ result.generatedRcaReport.reportId }})</strong>
                <div><strong>Component:</strong> {{ result.generatedRcaReport.affectedComponent }}</div>
                <div><strong>Category:</strong> {{ result.generatedRcaReport.failureCategory }}</div>
                <div><strong>Confidence:</strong> {{ result.generatedRcaReport.confidenceScore }}%</div>
                <div><strong>Suspected Cause:</strong> {{ result.generatedRcaReport.suspectedRootCause }}</div>
              </div>
            }
          </div>
        }
      </div>
    </div>
  `,
})
export class SimulationTabComponent {
  @Input() isAdmin = false;
  @Output() dataChanged = new EventEmitter<void>();
  @Output() inspectCall = new EventEmitter<string>();

  readonly scenarios = [
    'ASR_MISMATCH',
    'LLM_TIMEOUT',
    'TTS_ERROR',
    'TELEPHONY_DROP',
    'WEBHOOK_500',
    'HIGH_LATENCY',
  ];

  scenario = 'ASR_MISMATCH';
  agentId = 'AGENT-FLIGHT-01';
  language = 'en-IN';
  autoRunDetection = true;
  autoGenerateRca = true;
  seedCount = 520;

  busy = false;
  result: SimulationResult | null = null;
  err = '';

  constructor(private readonly api: VoiceGuardApiService) {}

  inject(): void {
    this.busy = true;
    this.err = '';
    this.api
      .injectFailure({
        scenario: this.scenario,
        agentId: this.agentId,
        language: this.language,
        autoRunDetection: this.autoRunDetection,
        autoGenerateRca: this.autoGenerateRca,
      })
      .subscribe({
        next: (res) => {
          this.result = res;
          this.busy = false;
          this.dataChanged.emit();
        },
        error: (e) => {
          this.err = e?.error?.message || e.message || 'Failure injection failed';
          this.busy = false;
        },
      });
  }

  seed(): void {
    this.busy = true;
    this.err = '';
    this.api.seedCalls(Number(this.seedCount) || 520).subscribe({
      next: (res) => {
        this.result = res;
        this.busy = false;
        this.dataChanged.emit();
      },
      error: (e) => {
        this.err = e?.error?.message || e.message || 'Seeding failed';
        this.busy = false;
      },
    });
  }
}
