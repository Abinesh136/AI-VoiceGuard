import { CommonModule } from '@angular/common';
import { Component, EventEmitter, NgZone, OnDestroy, OnInit, Output } from '@angular/core';
import { FormsModule } from '@angular/forms';
import {
  CallEventDto,
  CallRecordDto,
  FailureDto,
  LiveTurnResponseDto,
  RcaReportDto,
  SpeechAnalysisDto,
} from '../models/voiceguard.models';
import { VoiceGuardApiService } from '../services/voiceguard-api.service';

interface ChatTurn {
  timestamp: string;
  callerSpoken: string;
  asrTranscript: string;
  agentReply?: string;
  turnLatencyMs: number;
  faultProfile: string;
  qualityStatus?: string;
}

/**
 * Interactive Live Call Console:
 * - Live Call Session Management (Start / Utterance / Drop / Complete + Webhook)
 * - Real Browser Speech Processing (Web Speech API ASR + Web Audio API SNR Meter + Browser TTS)
 * - Quantitative Speech Telemetry (WER %, ASR Confidence %, SNR dB, Intent & Intent-Flip)
 * - Real-Time Failure Detection & Instant Root Cause Analysis
 */
@Component({
  selector: 'app-live-call-tab',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <div style="display: flex; flex-direction: column; gap: 18px">
      <!-- Live Call Session Header / Controls -->
      <div class="card">
        <div class="card-header">
          <div style="display: flex; align-items: center; gap: 10px; flex-wrap: wrap">
            <span
              class="live-dot"
              [class.live-dot-active]="activeCall?.callStatus === 'IN_PROGRESS'"
            ></span>
            <h3 class="card-title">Live Voice AI Call Console</h3>
            @if (activeCall) {
              <span class="badge badge-info mono">{{ activeCall.callId }}</span>
              <span
                class="badge"
                [class.badge-success]="activeCall.callStatus === 'SUCCESS'"
                [class.badge-info]="activeCall.callStatus === 'IN_PROGRESS'"
                [class.badge-warning]="activeCall.callStatus === 'DROPPED'"
                [class.badge-danger]="activeCall.callStatus === 'FAILED'"
              >
                {{ activeCall.callStatus }}
              </span>
              @if (activeCall.callStatus === 'IN_PROGRESS') {
                <span class="mono" style="font-size: 0.82rem; color: var(--text-secondary)">
                  {{ elapsedFormatted }}
                </span>
              }
            }
          </div>

          <div class="toolbar">
            @if (!activeCall || activeCall.callStatus !== 'IN_PROGRESS') {
              <select class="select" name="agentId" [(ngModel)]="agentId">
                @for (a of agents; track a) {
                  <option [value]="a">{{ a }}</option>
                }
              </select>
              <select class="select" name="language" [(ngModel)]="language">
                <option value="en-IN">en-IN</option>
                <option value="en-US">en-US</option>
                <option value="hi-IN">hi-IN</option>
                <option value="ta-IN">ta-IN</option>
                <option value="es-ES">es-ES</option>
              </select>
              <button class="btn btn-primary" (click)="startCall()" [disabled]="busy">
                Start Live Call
              </button>
            } @else {
              <label style="font-size: 0.8rem; display: flex; align-items: center; gap: 5px">
                <input type="checkbox" [(ngModel)]="enableTtsVoice" name="enableTtsVoice" />
                Speak AI Reply (TTS)
              </label>
              <button class="btn btn-secondary" (click)="endCall(false, false)" [disabled]="busy">
                End Call
              </button>
              <button class="btn btn-secondary" (click)="endCall(false, true)" [disabled]="busy">
                End + Webhook 500
              </button>
              <button class="btn btn-danger" (click)="endCall(true, false)" [disabled]="busy">
                Drop Call (SIP)
              </button>
            }
          </div>
        </div>

        @if (errorMsg) {
          <div class="alert alert-error" style="margin-bottom: 12px">{{ errorMsg }}</div>
        }
        @if (infoMsg) {
          <div class="alert alert-success" style="margin-bottom: 12px">{{ infoMsg }}</div>
        }

        @if (existingActiveCalls.length > 0 && (!activeCall || activeCall.callStatus !== 'IN_PROGRESS')) {
          <div style="display: flex; align-items: center; gap: 8px; flex-wrap: wrap; font-size: 0.82rem">
            <span style="color: var(--text-muted)">Resume active call:</span>
            @for (c of existingActiveCalls; track c.callId) {
              <button class="btn btn-secondary" style="padding: 4px 10px; font-size: 0.78rem" (click)="resumeCall(c)">
                {{ c.callId }} ({{ c.agentId }})
              </button>
            }
          </div>
        }
      </div>

      <!-- Speech Telemetry KPI Strip -->
      @if (latestSpeech) {
        <div class="kpi-grid">
          <div class="kpi-card">
            <div class="kpi-label">Word Error Rate (WER)</div>
            <div
              class="kpi-value"
              [style.color]="latestSpeech.wordErrorRate > 0.25 ? 'var(--danger)' : 'var(--success)'"
            >
              {{ (latestSpeech.wordErrorRate * 100) | number: '1.1-1' }}%
            </div>
            <div class="kpi-sub">Threshold: &le; 25.0% · {{ latestSpeech.wordCount }} words</div>
          </div>

          <div class="kpi-card">
            <div class="kpi-label">ASR Confidence</div>
            <div
              class="kpi-value"
              [style.color]="latestSpeech.asrConfidence < 0.65 ? 'var(--danger)' : 'var(--success)'"
            >
              {{ (latestSpeech.asrConfidence * 100) | number: '1.0-0' }}%
            </div>
            <div class="kpi-sub">Minimum: 65% · {{ latestSpeech.speakingRateWpm }} WPM</div>
          </div>

          <div class="kpi-card">
            <div class="kpi-label">Audio SNR / Noise</div>
            <div
              class="kpi-value"
              [style.color]="latestSpeech.audioSnrDb < 10 ? 'var(--danger)' : 'var(--accent)'"
            >
              {{ latestSpeech.audioSnrDb | number: '1.1-1' }} dB
            </div>
            <div class="kpi-sub">{{ latestSpeech.noiseLevel }}</div>
          </div>

          <div class="kpi-card">
            <div class="kpi-label">Detected Caller Intent</div>
            <div class="kpi-value" style="font-size: 1.15rem">
              {{ latestSpeech.detectedIntent }}
            </div>
            <div class="kpi-sub">
              @if (latestSpeech.intentFlipDetected) {
                <span class="badge badge-danger">INTENT FLIP (Expected {{ latestSpeech.expectedIntent }})</span>
              } @else {
                <span class="badge badge-success">{{ latestSpeech.qualityStatus }}</span>
              }
            </div>
          </div>
        </div>
      }

      <!-- Main Split Workspace: Left = Speech Input + Conversation | Right = Live Failure Detection & RCA -->
      <div class="split-grid">
        <!-- Left Column: Live Speech Capture & Conversation -->
        <div style="display: flex; flex-direction: column; gap: 18px">
          <div class="card">
            <div class="card-header">
              <h3 class="card-title">Speech Processing &amp; Utterance Input</h3>
              <div class="toolbar">
                <select class="select" name="faultProfile" [(ngModel)]="faultProfile">
                  <option value="NONE">Pipeline Mode: Healthy (Live)</option>
                  <option value="NOISY_ASR">Inject Fault: NOISY_ASR (Low SNR + Intent Flip)</option>
                  <option value="LLM_TIMEOUT">Inject Fault: LLM_TIMEOUT (2280ms)</option>
                  <option value="TTS_ERROR">Inject Fault: TTS_ERROR (HTTP 503)</option>
                  <option value="HIGH_LATENCY">Inject Fault: HIGH_LATENCY (SLA Breach)</option>
                  <option value="TELEPHONY_DROP">Inject Fault: TELEPHONY_DROP (SIP BYE)</option>
                </select>
              </div>
            </div>

            <!-- Microphone Capture + Live Audio Meter -->
            <div class="mic-panel">
              <div style="display: flex; align-items: center; gap: 10px; flex-wrap: wrap">
                <button
                  type="button"
                  class="btn"
                  [class.btn-danger]="isListening"
                  [class.btn-primary]="!isListening"
                  (click)="toggleMicrophone()"
                  [disabled]="!isCallActive || busy || !speechRecognitionSupported"
                >
                  {{ isListening ? 'Stop Mic & Send' : 'Speak via Microphone' }}
                </button>

                <div class="meter-wrap">
                  <div class="meter-label">
                    <span>Mic Level</span>
                    <span class="mono">Est. SNR: {{ liveSnrDb | number: '1.1-1' }} dB</span>
                  </div>
                  <div class="meter-track">
                    <div class="meter-fill" [style.width.%]="micVolumePercent"></div>
                  </div>
                </div>
              </div>

              @if (!speechRecognitionSupported) {
                <div style="font-size: 0.76rem; color: var(--text-muted); margin-top: 8px">
                  Browser Web Speech API is unavailable in this browser — use the quick utterances or text input below.
                </div>
              } @else if (interimTranscript) {
                <div class="interim-box">
                  <strong>Listening:</strong> "{{ interimTranscript }}"
                </div>
              }
            </div>

            <!-- Quick-Test Utterance Chips -->
            <div style="margin: 12px 0">
              <div style="font-size: 0.76rem; color: var(--text-muted); margin-bottom: 6px; font-weight: 600">
                Quick Test Utterances:
              </div>
              <div style="display: flex; flex-wrap: wrap; gap: 6px">
                @for (sample of sampleUtterances; track sample) {
                  <button
                    type="button"
                    class="chip-btn"
                    [disabled]="!isCallActive || busy"
                    (click)="useSampleUtterance(sample)"
                  >
                    {{ sample }}
                  </button>
                }
              </div>
            </div>

            <!-- Manual Utterance + Optional Reference Text for WER -->
            <form (ngSubmit)="submitUtterance()" style="display: flex; flex-direction: column; gap: 10px">
              <label style="font-size: 0.82rem; font-weight: 600">
                Caller Utterance (ASR Input)
                <input
                  class="input"
                  name="spokenText"
                  style="width: 100%; margin-top: 4px"
                  placeholder="Speak using mic or type what the caller said..."
                  [(ngModel)]="spokenText"
                  [disabled]="!isCallActive || busy"
                  required
                />
              </label>

              <label style="font-size: 0.82rem; font-weight: 600">
                Expected Reference Transcript <span style="font-weight: 400; color: var(--text-muted)">(optional — enables real WER comparison)</span>
                <input
                  class="input"
                  name="referenceTranscript"
                  style="width: 100%; margin-top: 4px"
                  placeholder="Leave blank to match caller utterance, or enter ground-truth phrase"
                  [(ngModel)]="referenceTranscript"
                  [disabled]="!isCallActive || busy"
                />
              </label>

              <div class="toolbar" style="justify-content: space-between">
                <label style="font-size: 0.82rem; display: flex; align-items: center; gap: 6px">
                  <input type="checkbox" name="autoRunRca" [(ngModel)]="autoRunRca" />
                  Auto-run Real-Time RCA on failure
                </label>
                <button
                  type="submit"
                  class="btn btn-primary"
                  [disabled]="!isCallActive || busy || !spokenText.trim()"
                >
                  Process Speech Turn
                </button>
              </div>
            </form>
          </div>

          <!-- Live Conversation Transcript -->
          <div class="card">
            <div class="card-header">
              <h3 class="card-title">Live Conversation Trace</h3>
              <span class="badge badge-info">{{ turns.length }} Turn(s)</span>
            </div>

            @if (turns.length === 0) {
              <p style="color: var(--text-muted); font-size: 0.86rem; margin: 0">
                Start a live call and speak or send an utterance to see live ASR transcription, speech analysis, and AI agent responses.
              </p>
            } @else {
              <div style="display: flex; flex-direction: column; gap: 10px">
                @for (t of turns; track $index) {
                  <div class="turn-card">
                    <div class="turn-meta">
                      <span class="mono">{{ t.timestamp }}</span>
                      <span class="mono">{{ t.turnLatencyMs }} ms</span>
                      @if (t.faultProfile !== 'NONE') {
                        <span class="badge badge-warning">{{ t.faultProfile }}</span>
                      }
                    </div>
                    <div><strong>Caller (Expected):</strong> {{ t.callerSpoken }}</div>
                    <div>
                      <strong>ASR Transcript:</strong> {{ t.asrTranscript }}
                      @if (t.qualityStatus && t.qualityStatus !== 'HEALTHY') {
                        <span class="badge badge-danger" style="margin-left: 6px">{{ t.qualityStatus }}</span>
                      }
                    </div>
                    @if (t.agentReply) {
                      <div style="color: var(--accent)">
                        <strong>AI Agent (LLM &rarr; TTS):</strong> {{ t.agentReply }}
                      </div>
                    } @else {
                      <div style="color: var(--danger)">
                        <strong>AI Agent:</strong> No audio response generated (upstream pipeline failure).
                      </div>
                    }
                  </div>
                }
              </div>
            }
          </div>
        </div>

        <!-- Right Column: Real-Time Pipeline Events, Failure Detection & Instant RCA -->
        <div style="display: flex; flex-direction: column; gap: 18px">
          <!-- Real-Time Failure Detection -->
          <div class="card">
            <div class="card-header">
              <h3 class="card-title">Real-Time Failure Detection</h3>
              <span
                class="badge"
                [class.badge-danger]="detectedFailures.length > 0"
                [class.badge-success]="detectedFailures.length === 0"
              >
                {{ detectedFailures.length }} Failure(s)
              </span>
            </div>

            @if (detectedFailures.length === 0) {
              <p style="color: var(--text-muted); font-size: 0.85rem; margin: 0">
                No failures detected in the current call session. Select a fault profile or speak with degraded reference matching to test real-time detection.
              </p>
            } @else {
              <div style="display: flex; flex-direction: column; gap: 8px">
                @for (f of detectedFailures; track f.failureId) {
                  <div class="timeline-item error">
                    <div style="display: flex; justify-content: space-between; gap: 8px; align-items: center">
                      <strong>{{ f.component }} · {{ f.failureCategory }}</strong>
                      <span class="badge badge-danger">{{ f.severity }}</span>
                    </div>
                    <div style="font-size: 0.82rem; margin-top: 4px">{{ f.errorDescription }}</div>
                  </div>
                }
              </div>
            }
          </div>

          <!-- Instant Evidence-Based RCA -->
          <div class="card">
            <div class="card-header">
              <h3 class="card-title">Instant Root Cause Analysis (RCA)</h3>
              @if (activeCall) {
                <button class="btn btn-secondary" (click)="inspectCall.emit(activeCall.callId)">
                  Open in Call Investigation
                </button>
              }
            </div>

            @if (!latestRca) {
              <p style="color: var(--text-muted); font-size: 0.85rem; margin: 0">
                When a failure is detected during the live call, VoiceGuard immediately computes an evidence-based RCA hypothesis here and broadcasts it to the Live Stream.
              </p>
            } @else {
              <div class="transcript-box">
                <div style="display: flex; justify-content: space-between; align-items: center; gap: 8px; flex-wrap: wrap">
                  <strong class="mono">{{ latestRca.reportId }}</strong>
                  <div style="display: flex; gap: 6px">
                    <span class="badge badge-danger">{{ latestRca.affectedComponent }}</span>
                    <span class="badge badge-purple">Confidence {{ latestRca.confidenceScore }}%</span>
                  </div>
                </div>
                <div><strong>Category:</strong> {{ latestRca.failureCategory }}</div>
                <div><strong>Suspected Root Cause:</strong> {{ latestRca.suspectedRootCause }}</div>
                <div><strong>Customer Impact:</strong> {{ latestRca.customerImpact }}</div>
                <div><strong>Recommended Action:</strong> {{ latestRca.recommendedAction }}</div>
                <div style="margin-top: 6px">
                  <strong>Chronological Evidence:</strong>
                  <pre class="evidence-pre">{{ latestRca.supportingEvidence }}</pre>
                </div>
              </div>
            }
          </div>

          <!-- Live Pipeline Events Timeline -->
          <div class="card">
            <div class="card-header">
              <h3 class="card-title">Live Call Pipeline Trace</h3>
              <span class="badge badge-info">{{ callEvents.length }} Event(s)</span>
            </div>

            @if (callEvents.length === 0) {
              <p style="color: var(--text-muted); font-size: 0.85rem; margin: 0">
                Pipeline stages (TELEPHONY &rarr; ASR &rarr; LLM &rarr; TTS &rarr; WEBHOOK) will appear here in real time.
              </p>
            } @else {
              <div class="timeline">
                @for (ev of callEvents; track ev.eventId) {
                  <div
                    class="timeline-item"
                    [class.success]="ev.eventStatus === 'SUCCESS'"
                    [class.warning]="ev.eventStatus === 'WARNING'"
                    [class.error]="ev.eventStatus === 'ERROR' || ev.eventStatus === 'TIMEOUT'"
                  >
                    <div style="display: flex; justify-content: space-between; gap: 8px; align-items: center">
                      <strong>{{ ev.component }} · {{ ev.eventType }}</strong>
                      <span class="mono" style="font-size: 0.76rem">
                        {{ ev.latencyMs }} ms · {{ ev.eventStatus }}
                      </span>
                    </div>
                    @if (ev.errorMessage) {
                      <div style="font-size: 0.8rem; color: var(--danger); margin-top: 3px">
                        {{ ev.errorCode ? ev.errorCode + ': ' : '' }}{{ ev.errorMessage }}
                      </div>
                    }
                  </div>
                }
              </div>
            }
          </div>
        </div>
      </div>
    </div>
  `,
  styles: [
    `
      .live-dot {
        width: 11px;
        height: 11px;
        border-radius: 50%;
        background: var(--text-muted);
      }
      .live-dot-active {
        background: var(--danger);
        box-shadow: 0 0 0 4px var(--danger-soft);
        animation: livePulse 1.2s infinite;
      }
      @keyframes livePulse {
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
      .btn-danger {
        background: var(--danger);
        color: #fff;
      }
      .btn-danger:hover:not(:disabled) {
        background: #b91c1c;
      }
      .mic-panel {
        background: var(--bg-subtle);
        border: 1px solid var(--border);
        border-radius: 10px;
        padding: 12px 14px;
      }
      .meter-wrap {
        flex: 1;
        min-width: 180px;
      }
      .meter-label {
        display: flex;
        justify-content: space-between;
        font-size: 0.75rem;
        color: var(--text-muted);
        margin-bottom: 4px;
      }
      .meter-track {
        height: 8px;
        border-radius: 999px;
        background: var(--border);
        overflow: hidden;
      }
      .meter-fill {
        height: 100%;
        background: linear-gradient(90deg, var(--success), var(--accent));
        transition: width 0.08s linear;
      }
      .interim-box {
        margin-top: 8px;
        font-size: 0.82rem;
        color: var(--accent);
        background: var(--accent-soft);
        padding: 6px 10px;
        border-radius: 6px;
      }
      .chip-btn {
        border: 1px solid var(--border);
        background: var(--bg-subtle);
        color: var(--text-primary);
        border-radius: 999px;
        padding: 5px 10px;
        font-size: 0.76rem;
        cursor: pointer;
        transition: border-color 0.15s, background 0.15s;
      }
      .chip-btn:hover:not(:disabled) {
        border-color: var(--accent);
        background: var(--accent-soft);
      }
      .chip-btn:disabled {
        opacity: 0.5;
        cursor: not-allowed;
      }
      .turn-card {
        border: 1px solid var(--border);
        background: var(--bg-subtle);
        border-radius: 8px;
        padding: 10px 12px;
        font-size: 0.84rem;
        display: flex;
        flex-direction: column;
        gap: 4px;
      }
      .turn-meta {
        display: flex;
        gap: 10px;
        align-items: center;
        font-size: 0.74rem;
        color: var(--text-muted);
      }
      .evidence-pre {
        margin: 4px 0 0;
        white-space: pre-wrap;
        font-family: 'JetBrains Mono', monospace;
        font-size: 0.76rem;
        background: #fff;
        border: 1px solid var(--border);
        border-radius: 6px;
        padding: 8px;
        color: var(--text-secondary);
      }
    `,
  ],
})
export class LiveCallTabComponent implements OnInit, OnDestroy {
  @Output() dataChanged = new EventEmitter<void>();
  @Output() inspectCall = new EventEmitter<string>();

  readonly agents = [
    'AGENT-FLIGHT-01',
    'AGENT-SUPPORT-02',
    'AGENT-BILLING-03',
    'AGENT-ORDERS-04',
    'AGENT-BOOKING-05',
  ];

  readonly sampleUtterances = [
    'I want to cancel my flight.',
    'Please refund my cancelled subscription.',
    'What is my account balance for this month?',
    'Can you reschedule my appointment to tomorrow morning?',
    'Tell me my delivery ETA.',
  ];

  agentId = 'AGENT-FLIGHT-01';
  language = 'en-IN';
  faultProfile = 'NONE';
  autoRunRca = true;
  enableTtsVoice = true;

  spokenText = '';
  referenceTranscript = '';
  interimTranscript = '';
  capturedConfidence: number | null = null;
  liveSnrDb = 22.5;
  micVolumePercent = 0;

  activeCall: CallRecordDto | null = null;
  existingActiveCalls: CallRecordDto[] = [];
  latestSpeech: SpeechAnalysisDto | null = null;
  latestRca: RcaReportDto | null = null;
  detectedFailures: FailureDto[] = [];
  callEvents: CallEventDto[] = [];
  turns: ChatTurn[] = [];

  busy = false;
  isListening = false;
  errorMsg = '';
  infoMsg = '';
  elapsedSeconds = 0;

  readonly speechRecognitionSupported =
    typeof window !== 'undefined' &&
    Boolean((window as any).SpeechRecognition || (window as any).webkitSpeechRecognition);

  private recognition: any = null;
  private audioContext: AudioContext | null = null;
  private mediaStream: MediaStream | null = null;
  private meterTimer: ReturnType<typeof setInterval> | null = null;
  private callTimer: ReturnType<typeof setInterval> | null = null;
  private utteranceStartedAt = 0;

  constructor(
    private readonly api: VoiceGuardApiService,
    private readonly zone: NgZone
  ) {}

  get isCallActive(): boolean {
    return this.activeCall?.callStatus === 'IN_PROGRESS';
  }

  get elapsedFormatted(): string {
    const mins = Math.floor(this.elapsedSeconds / 60);
    const secs = this.elapsedSeconds % 60;
    return `${String(mins).padStart(2, '0')}:${String(secs).padStart(2, '0')}`;
  }

  ngOnInit(): void {
    this.loadActiveCalls();
  }

  ngOnDestroy(): void {
    this.stopMicrophoneResources();
    this.stopCallTimer();
  }

  loadActiveCalls(): void {
    this.api.getActiveLiveCalls().subscribe({
      next: (calls) => {
        this.existingActiveCalls = calls;
      },
      error: () => {
        // Non-blocking
      },
    });
  }

  startCall(): void {
    this.busy = true;
    this.errorMsg = '';
    this.infoMsg = '';
    this.api
      .startLiveCall({
        agentId: this.agentId,
        language: this.language,
        simulated: false,
      })
      .subscribe({
        next: (call) => {
          this.activeCall = call;
          this.turns = [];
          this.callEvents = [];
          this.detectedFailures = [];
          this.latestSpeech = null;
          this.latestRca = null;
          this.spokenText = '';
          this.referenceTranscript = '';
          this.elapsedSeconds = 0;
          this.startCallTimer();
          this.refreshCallEvents(call.callId);
          this.infoMsg = `Live call ${call.callId} connected. Speak via microphone or submit an utterance.`;
          this.busy = false;
          this.dataChanged.emit();
        },
        error: (e) => {
          this.errorMsg = e?.error?.message || e.message || 'Failed to start live call';
          this.busy = false;
        },
      });
  }

  resumeCall(call: CallRecordDto): void {
    this.activeCall = call;
    this.agentId = call.agentId;
    this.language = call.language;
    this.turns = [];
    this.detectedFailures = [];
    this.latestSpeech = null;
    this.latestRca = null;
    this.elapsedSeconds = call.durationSeconds || 0;
    this.startCallTimer();
    this.refreshCallEvents(call.callId);
    this.infoMsg = `Resumed active live call ${call.callId}.`;
  }

  useSampleUtterance(sample: string): void {
    this.spokenText = sample;
    if (!this.referenceTranscript) {
      this.referenceTranscript = sample;
    }
  }

  toggleMicrophone(): void {
    if (this.isListening) {
      this.stopMicrophoneResources();
      if (this.spokenText.trim()) {
        this.submitUtterance();
      }
      return;
    }
    this.startMicrophoneCapture();
  }

  submitUtterance(): void {
    if (!this.activeCall || !this.isCallActive || !this.spokenText.trim()) {
      return;
    }

    const spoken = this.spokenText.trim();
    const ref = this.referenceTranscript.trim() || undefined;
    const durationMs =
      this.utteranceStartedAt > 0 ? Math.max(800, Date.now() - this.utteranceStartedAt) : undefined;

    this.busy = true;
    this.errorMsg = '';
    this.infoMsg = '';
    this.stopMicrophoneResources();

    this.api
      .sendLiveUtterance(this.activeCall.callId, {
        spokenText: spoken,
        referenceTranscript: ref,
        asrConfidence: this.capturedConfidence ?? undefined,
        audioSnrDb: this.liveSnrDb,
        audioDurationMs: durationMs,
        faultProfile: this.faultProfile,
        autoRunRca: this.autoRunRca,
      })
      .subscribe({
        next: (res: LiveTurnResponseDto) => {
          this.activeCall = res.call;
          this.latestSpeech = res.speechAnalysis ?? null;
          this.detectedFailures = res.detectedFailures ?? [];
          if (res.rcaReport) {
            this.latestRca = res.rcaReport;
          }
          if (res.events?.length) {
            this.callEvents = [...this.callEvents, ...res.events];
          }
          this.turns = [
            {
              timestamp: new Date().toLocaleTimeString(),
              callerSpoken: res.speechAnalysis?.referenceTranscript || spoken,
              asrTranscript: res.speechAnalysis?.asrTranscript || spoken,
              agentReply: res.agentReply,
              turnLatencyMs: res.turnLatencyMs,
              faultProfile: res.faultProfileApplied,
              qualityStatus: res.speechAnalysis?.qualityStatus,
            },
            ...this.turns,
          ];

          if (res.agentReply && this.enableTtsVoice && res.faultProfileApplied !== 'TTS_ERROR') {
            this.speakAgentReply(res.agentReply);
          }

          if (res.call.callStatus !== 'IN_PROGRESS') {
            this.stopCallTimer();
            this.loadActiveCalls();
          }

          this.spokenText = '';
          this.referenceTranscript = '';
          this.capturedConfidence = null;
          this.utteranceStartedAt = 0;
          this.busy = false;
          this.dataChanged.emit();
        },
        error: (e) => {
          this.errorMsg = e?.error?.message || e.message || 'Failed to process live speech turn';
          this.busy = false;
        },
      });
  }

  endCall(dropped: boolean, simulateWebhookFailure: boolean): void {
    if (!this.activeCall) {
      return;
    }
    this.busy = true;
    this.errorMsg = '';
    this.stopMicrophoneResources();

    this.api
      .endLiveCall(this.activeCall.callId, {
        dropped,
        disconnectReason: dropped ? 'Simulated carrier SIP disconnect from Live Call Console' : undefined,
        triggerWebhook: !dropped,
        simulateWebhookFailure,
      })
      .subscribe({
        next: (res) => {
          this.activeCall = res.call;
          this.detectedFailures = res.detectedFailures ?? this.detectedFailures;
          if (res.rcaReport) {
            this.latestRca = res.rcaReport;
          }
          if (res.events?.length) {
            this.callEvents = [...this.callEvents, ...res.events];
          }
          this.stopCallTimer();
          this.loadActiveCalls();
          this.infoMsg = `Call ${res.call.callId} finalized with status ${res.call.callStatus}.`;
          this.busy = false;
          this.dataChanged.emit();
        },
        error: (e) => {
          this.errorMsg = e?.error?.message || e.message || 'Failed to end live call';
          this.busy = false;
        },
      });
  }

  private refreshCallEvents(callId: string): void {
    this.api.getCallEvents(callId).subscribe({
      next: (events) => {
        this.callEvents = events;
      },
      error: () => {},
    });
  }

  private startMicrophoneCapture(): void {
    const SpeechRec = (window as any).SpeechRecognition || (window as any).webkitSpeechRecognition;
    if (!SpeechRec) {
      this.errorMsg = 'Web Speech API is not supported in this browser.';
      return;
    }

    this.errorMsg = '';
    this.interimTranscript = '';
    this.capturedConfidence = null;
    this.utteranceStartedAt = Date.now();
    this.isListening = true;

    this.startAudioLevelMeter();

    const recognition = new SpeechRec();
    recognition.lang = this.language;
    recognition.interimResults = true;
    recognition.continuous = false;
    recognition.maxAlternatives = 1;

    recognition.onresult = (event: any) => {
      this.zone.run(() => {
        let interim = '';
        let finalText = '';
        for (let i = event.resultIndex; i < event.results.length; i++) {
          const res = event.results[i];
          if (res.isFinal) {
            finalText += res[0].transcript;
            if (typeof res[0].confidence === 'number' && res[0].confidence > 0) {
              this.capturedConfidence = Number(res[0].confidence.toFixed(3));
            }
          } else {
            interim += res[0].transcript;
          }
        }
        this.interimTranscript = interim;
        if (finalText.trim()) {
          this.spokenText = finalText.trim();
        }
      });
    };

    recognition.onerror = (event: any) => {
      this.zone.run(() => {
        if (event.error !== 'no-speech' && event.error !== 'aborted') {
          this.errorMsg = `Microphone recognition error: ${event.error}`;
        }
        this.stopMicrophoneResources();
      });
    };

    recognition.onend = () => {
      this.zone.run(() => {
        const hadText = Boolean(this.spokenText.trim());
        this.stopMicrophoneResources();
        if (hadText && this.isCallActive && !this.busy) {
          this.submitUtterance();
        }
      });
    };

    this.recognition = recognition;
    try {
      recognition.start();
    } catch {
      this.stopMicrophoneResources();
    }
  }

  private startAudioLevelMeter(): void {
    if (!navigator.mediaDevices?.getUserMedia) {
      return;
    }
    navigator.mediaDevices
      .getUserMedia({ audio: true })
      .then((stream) => {
        this.mediaStream = stream;
        const AudioCtx = window.AudioContext || (window as any).webkitAudioContext;
        if (!AudioCtx) {
          return;
        }
        const ctx = new AudioCtx();
        this.audioContext = ctx;
        const source = ctx.createMediaStreamSource(stream);
        const analyser = ctx.createAnalyser();
        analyser.fftSize = 256;
        source.connect(analyser);

        const data = new Uint8Array(analyser.frequencyBinCount);
        let noiseFloor = 8;

        this.meterTimer = setInterval(() => {
          analyser.getByteFrequencyData(data);
          let sum = 0;
          for (let i = 0; i < data.length; i++) {
            sum += data[i];
          }
          const avg = sum / data.length;
          if (avg > 1 && avg < noiseFloor) {
            noiseFloor = avg;
          }
          const snrEstimate = 20 * Math.log10(Math.max(avg, 1) / Math.max(noiseFloor, 1)) + 12;
          this.zone.run(() => {
            this.micVolumePercent = Math.min(100, Math.round((avg / 110) * 100));
            this.liveSnrDb = Number(Math.max(4, Math.min(35, snrEstimate)).toFixed(1));
          });
        }, 120);
      })
      .catch(() => {
        // Fallback smoothly if mic permission denied
      });
  }

  private stopMicrophoneResources(): void {
    this.isListening = false;
    this.interimTranscript = '';
    this.micVolumePercent = 0;

    if (this.recognition) {
      try {
        this.recognition.onend = null;
        this.recognition.stop();
      } catch {
        // Ignore already-stopped recognition
      }
      this.recognition = null;
    }
    if (this.meterTimer !== null) {
      clearInterval(this.meterTimer);
      this.meterTimer = null;
    }
    if (this.mediaStream) {
      this.mediaStream.getTracks().forEach((t) => t.stop());
      this.mediaStream = null;
    }
    if (this.audioContext) {
      this.audioContext.close().catch(() => {});
      this.audioContext = null;
    }
  }

  private speakAgentReply(text: string): void {
    if (typeof window === 'undefined' || !('speechSynthesis' in window)) {
      return;
    }
    try {
      window.speechSynthesis.cancel();
      const utterance = new SpeechSynthesisUtterance(text);
      utterance.lang = this.language;
      window.speechSynthesis.speak(utterance);
    } catch {
      // Ignore synthesis errors in restricted environments
    }
  }

  private startCallTimer(): void {
    this.stopCallTimer();
    this.callTimer = setInterval(() => {
      this.elapsedSeconds++;
    }, 1000);
  }

  private stopCallTimer(): void {
    if (this.callTimer !== null) {
      clearInterval(this.callTimer);
      this.callTimer = null;
    }
  }
}
