import { Component, EventEmitter, Input, OnChanges, OnDestroy, OnInit, Output, SimpleChanges, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ApiService } from '../../core/api.service';
import { RealtimeService } from '../../core/realtime.service';
import { SpeechService } from '../../core/speech.service';
import { WebRtcService } from '../../core/webrtc.service';
import {
  CallSession,
  CallTranscript,
  DeliveryOrder,
  FALLBACK_LANGUAGES,
  QuickPhrase,
  SupportedLanguage,
  User
} from '../../core/models';

@Component({
  selector: 'app-call-overlay',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <div class="call-backdrop" (click)="$event.stopPropagation()">
      <div class="call-shell">
        <!-- Top Header -->
        <div class="call-header">
          <div class="bridge-row">
            <span class="bridge-pill">
              <span class="live-dot"></span>
              {{ getLangName(customerLang()) }} ⇄ {{ getLangName(partnerLang()) }} • Live AI Voice
            </span>
            <span class="webrtc-pill" [class.connected]="webrtc.connectionState() === 'connected'">
              {{ webrtc.connectionState() === 'connected' ? 'WebRTC P2P Live' : 'WebRTC + AI Voice Bridge' }}
            </span>
          </div>

          <div class="peer-card">
            <div class="peer-avatar">{{ activeSpeakerRole() === 'CUSTOMER' ? (partner?.avatarInitials || 'RK') : (customer?.avatarInitials || 'PS') }}</div>
            <div class="peer-info">
              <div class="peer-name">
                {{ viewerRole === 'CUSTOMER' ? (partner?.name || 'Ravi Kumar') : (customer?.name || 'Priya Sundaram') }}
                <span class="peer-role">• {{ viewerRole === 'CUSTOMER' ? 'Delivery Partner' : 'Customer' }}</span>
              </div>
              <div class="peer-meta">Order #{{ order.orderCode }} • {{ formattedTimer() }} • Sentiment: {{ session.avgSentiment | number:'1.2-2' }}</div>
            </div>
            <div class="risk-badge" [class.risk-high]="session.riskLevel === 'HIGH'" [class.risk-med]="session.riskLevel === 'MEDIUM'">
              {{ session.riskLevel === 'HIGH' ? 'Escalation Risk' : (session.riskLevel === 'MEDIUM' ? 'Watch' : 'Healthy Tone') }}
            </div>
          </div>

          <!-- Live 8-Language Pair Controls -->
          <div class="lang-bar">
            <div class="lang-select-box">
              <label>Customer Language</label>
              <select [ngModel]="customerLang()" (ngModelChange)="onLangChange('CUSTOMER', $event)">
                @for (lang of languages; track lang.code) {
                  <option [value]="lang.code">{{ lang.name }} ({{ lang.nativeName }})</option>
                }
              </select>
            </div>
            <div class="lang-arrow">⇄</div>
            <div class="lang-select-box">
              <label>Partner Language</label>
              <select [ngModel]="partnerLang()" (ngModelChange)="onLangChange('PARTNER', $event)">
                @for (lang of languages; track lang.code) {
                  <option [value]="lang.code">{{ lang.name }} ({{ lang.nativeName }})</option>
                }
              </select>
            </div>
            <button class="auto-btn" [class.on]="autoDetect()" (click)="toggleAutoDetect()" type="button">
              Auto-Detect {{ autoDetect() ? 'ON' : 'OFF' }}
            </button>
          </div>
        </div>

        <!-- Animated Audio Waveform -->
        <div class="waveform-strip" [class.active]="speech.isListening() || speech.isSpeaking()">
          @for (bar of waveBars; track $index) {
            <span class="wave-bar" [style.animationDelay]="($index * 70) + 'ms'" [style.height.px]="bar"></span>
          }
          <span class="wave-status">
            @if (speech.isListening()) {
              Listening in {{ getLangName(activeSpeakerLang()) }}... {{ speech.interimTranscript() }}
            } @else if (speech.isSpeaking()) {
              Speaking translated AI voice output...
            } @else {
              Tap Mic to speak or use Quick Voice Chips below
            }
          </span>
        </div>

        <!-- Escalation Alert Banner (ConvoZen Test Case 1) -->
        @if (escalationBanner()) {
          <div class="escalation-banner">
            <strong>ConvoZen Escalation Triggered:</strong> {{ escalationBanner() }} — Supervisor console notified with full context!
          </div>
        }

        <!-- Live Dual Subtitles Stream -->
        <div class="subtitle-stream">
          @if (transcripts().length === 0) {
            <div class="empty-stream">
              <p>Real-time dual subtitles will appear here automatically.</p>
              <p class="sub-hint">Speak in any of the 8 Indian languages — QuickVaani detects the language, translates it live, and speaks the translated voice to the listener.</p>
            </div>
          }

          @for (t of transcripts(); track t.id) {
            <div class="sub-bubble" [class.from-customer]="t.speakerRole === 'CUSTOMER'" [class.from-partner]="t.speakerRole === 'PARTNER'">
              <div class="sub-meta">
                <span class="sub-speaker">
                  {{ t.speakerName }} ({{ getLangName(t.detectedLanguage) }})
                </span>
                <div class="sub-actions">
                  @if (t.triggerTags) {
                    <span class="trigger-chip">{{ t.triggerTags }}</span>
                  }
                  <button class="tts-btn" type="button" (click)="replayTts(t)" title="Play Translated Voice">
                    🔊 {{ getLangName(t.targetLanguage) }}
                  </button>
                </div>
              </div>
              <div class="sub-original">{{ t.originalText }}</div>
              <div class="sub-divider">↓ AI Translated to {{ getLangName(t.targetLanguage) }}</div>
              <div class="sub-translated">{{ t.translatedText }}</div>
              @if (t.englishGloss && t.detectedLanguage !== 'en-IN' && t.targetLanguage !== 'en-IN') {
                <div class="sub-gloss">EN context: {{ t.englishGloss }}</div>
              }
            </div>
          }
        </div>

        <!-- Active Speaker Switch & Quick Voice Chips -->
        <div class="composer-area">
          <div class="speaker-switcher">
            <span class="switch-label">Speaking as:</span>
            <button type="button" class="role-pill" [class.active]="activeSpeakerRole() === 'CUSTOMER'" (click)="setSpeakerRole('CUSTOMER')">
              Customer ({{ getLangName(customerLang()) }})
            </button>
            <button type="button" class="role-pill" [class.active]="activeSpeakerRole() === 'PARTNER'" (click)="setSpeakerRole('PARTNER')">
              Partner ({{ getLangName(partnerLang()) }})
            </button>
            <button type="button" class="demo-trigger-btn" (click)="simulateEscalationUtterance()" title="Test ConvoZen Escalation Monitoring">
              ⚡ Test Escalation
            </button>
            <button type="button" class="demo-cod-btn" (click)="simulateCodComplianceUtterance()" title="Test ConvoZen COD Collections">
              ₹ Test COD Script
            </button>
          </div>

          <div class="quick-chips">
            @for (qp of quickPhrases(); track qp.id) {
              <button type="button" class="q-chip" (click)="sendSpokenText(qp.localized)" [disabled]="sending()">
                {{ qp.localized }}
              </button>
            }
          </div>

          <form class="voice-input-row" (ngSubmit)="submitTypedSpeech()">
            <button
              type="button"
              class="mic-btn"
              [class.listening]="speech.isListening()"
              (click)="toggleMic()"
              title="Speak using Browser STT">
              {{ speech.isListening() ? '⏹ Stop Mic' : '🎙 Speak' }}
            </button>
            <input
              class="voice-input"
              [(ngModel)]="typedUtterance"
              name="typedUtterance"
              [placeholder]="'Speak or type in ' + getLangName(activeSpeakerLang()) + ' (auto-detect supported)...'"
            />
            <button type="submit" class="send-voice-btn" [disabled]="sending() || !typedUtterance.trim()">
              {{ sending() ? '...' : 'Translate & Speak' }}
            </button>
          </form>
        </div>

        <!-- Bottom Call Controls -->
        <div class="call-controls">
          <button type="button" class="ctrl-btn" [class.ctrl-muted]="webrtc.micMuted()" (click)="webrtc.toggleMute()">
            <span class="ctrl-icon">{{ webrtc.micMuted() ? '🔇' : '🎙' }}</span>
            <span>{{ webrtc.micMuted() ? 'Unmute' : 'Mute' }}</span>
          </button>

          <button type="button" class="ctrl-btn ctrl-speaker" [class.ctrl-off]="!speech.speakerEnabled()" (click)="toggleSpeaker()">
            <span class="ctrl-icon">🔊</span>
            <span>{{ speech.speakerEnabled() ? 'AI Voice ON' : 'AI Voice OFF' }}</span>
          </button>

          <button type="button" class="ctrl-btn" (click)="webrtc.toggleDucking()">
            <span class="ctrl-icon">🎚</span>
            <span>{{ webrtc.rawAudioDucked() ? 'Raw Ducked' : 'Raw Loud' }}</span>
          </button>

          <button type="button" class="ctrl-btn ctrl-end" (click)="endCall()" [disabled]="ending()">
            <span class="ctrl-icon">📞</span>
            <span>{{ ending() ? 'Summarizing...' : 'End Call' }}</span>
          </button>
        </div>

        <!-- Post-Call AI Summary Overlay -->
        @if (callEndedSummary()) {
          <div class="summary-overlay">
            <div class="summary-card">
              <div class="summary-badge">✨ AI-Generated Call Summary</div>
              <h3>Call Completed • Order #{{ order.orderCode }}</h3>
              <p class="summary-lang">{{ getLangName(customerLang()) }} ⇄ {{ getLangName(partnerLang()) }}</p>
              <pre class="summary-text">{{ callEndedSummary() }}</pre>
              <button type="button" class="btn btn-primary" style="width:100%" (click)="closed.emit()">
                Done & Return to Delivery
              </button>
            </div>
          </div>
        }
      </div>
    </div>
  `,
  styles: [`
    .call-backdrop {
      position: fixed;
      inset: 0;
      z-index: 1000;
      background: rgba(15, 23, 42, 0.72);
      backdrop-filter: blur(8px);
      display: flex;
      align-items: center;
      justify-content: center;
      padding: 16px;
    }
    .call-shell {
      position: relative;
      width: 100%;
      max-width: 720px;
      max-height: 92vh;
      display: flex;
      flex-direction: column;
      border-radius: 26px;
      overflow: hidden;
      background: radial-gradient(circle at top right, #312e81 0%, #1e1b4b 45%, #0f172a 100%);
      color: #f8fafc;
      box-shadow: 0 28px 80px rgba(15, 23, 42, 0.55);
      border: 1px solid rgba(165, 180, 252, 0.2);
    }
    .call-header {
      padding: 18px 20px 14px;
      border-bottom: 1px solid rgba(255, 255, 255, 0.08);
    }
    .bridge-row {
      display: flex;
      align-items: center;
      justify-content: space-between;
      gap: 10px;
      margin-bottom: 12px;
      flex-wrap: wrap;
    }
    .bridge-pill {
      display: inline-flex;
      align-items: center;
      gap: 8px;
      padding: 5px 12px;
      border-radius: 999px;
      background: rgba(129, 140, 248, 0.22);
      border: 1px solid rgba(165, 180, 252, 0.35);
      font-size: 0.78rem;
      font-weight: 700;
      color: #e0e7ff;
    }
    .webrtc-pill {
      font-size: 0.72rem;
      font-weight: 600;
      padding: 4px 10px;
      border-radius: 999px;
      background: rgba(16, 185, 129, 0.16);
      color: #6ee7b7;
      border: 1px solid rgba(16, 185, 129, 0.3);
    }
    .peer-card {
      display: flex;
      align-items: center;
      gap: 12px;
      background: rgba(255, 255, 255, 0.07);
      border: 1px solid rgba(255, 255, 255, 0.1);
      border-radius: 16px;
      padding: 12px 14px;
      margin-bottom: 12px;
    }
    .peer-avatar {
      width: 44px;
      height: 44px;
      border-radius: 50%;
      background: linear-gradient(135deg, #6366f1, #10b981);
      display: flex;
      align-items: center;
      justify-content: center;
      font-weight: 800;
      color: #fff;
      flex-shrink: 0;
    }
    .peer-info { flex: 1; min-width: 0; }
    .peer-name { font-weight: 700; font-size: 0.98rem; }
    .peer-role { font-weight: 500; color: #c7d2fe; font-size: 0.84rem; }
    .peer-meta { font-size: 0.78rem; color: #94a3b8; margin-top: 2px; }
    .risk-badge {
      padding: 5px 10px;
      border-radius: 999px;
      font-size: 0.72rem;
      font-weight: 700;
      background: rgba(16, 185, 129, 0.18);
      color: #6ee7b7;
    }
    .risk-badge.risk-med { background: rgba(245, 158, 11, 0.22); color: #fcd34d; }
    .risk-badge.risk-high { background: rgba(239, 68, 68, 0.28); color: #fca5a5; }

    .lang-bar {
      display: grid;
      grid-template-columns: 1fr auto 1fr auto;
      gap: 8px;
      align-items: end;
    }
    .lang-select-box label {
      display: block;
      font-size: 0.68rem;
      color: #a5b4fc;
      margin-bottom: 4px;
      font-weight: 600;
      text-transform: uppercase;
      letter-spacing: 0.04em;
    }
    .lang-select-box select {
      width: 100%;
      background: rgba(15, 23, 42, 0.65);
      color: #f8fafc;
      border: 1px solid rgba(165, 180, 252, 0.3);
      border-radius: 10px;
      padding: 7px 9px;
      font-size: 0.8rem;
    }
    .lang-arrow { padding-bottom: 7px; color: #818cf8; font-weight: 800; }
    .auto-btn {
      background: rgba(255, 255, 255, 0.08);
      color: #cbd5e1;
      border: 1px solid rgba(255, 255, 255, 0.18);
      border-radius: 10px;
      padding: 7px 10px;
      font-size: 0.75rem;
      font-weight: 700;
      cursor: pointer;
    }
    .auto-btn.on {
      background: rgba(16, 185, 129, 0.22);
      color: #6ee7b7;
      border-color: rgba(16, 185, 129, 0.45);
    }

    .waveform-strip {
      display: flex;
      align-items: center;
      gap: 4px;
      padding: 10px 20px;
      background: rgba(15, 23, 42, 0.45);
      border-bottom: 1px solid rgba(255, 255, 255, 0.06);
      min-height: 48px;
    }
    .wave-bar {
      width: 4px;
      border-radius: 4px;
      background: linear-gradient(180deg, #818cf8, #34d399);
      opacity: 0.5;
      transition: opacity 0.2s;
    }
    .waveform-strip.active .wave-bar {
      opacity: 1;
      animation: wave-bounce 0.8s ease-in-out infinite;
    }
    .wave-status {
      margin-left: 12px;
      font-size: 0.78rem;
      color: #c7d2fe;
      white-space: nowrap;
      overflow: hidden;
      text-overflow: ellipsis;
    }

    .escalation-banner {
      background: rgba(239, 68, 68, 0.22);
      border-bottom: 1px solid rgba(248, 113, 113, 0.45);
      color: #fecaca;
      padding: 9px 20px;
      font-size: 0.8rem;
    }

    .subtitle-stream {
      flex: 1;
      overflow-y: auto;
      padding: 16px 20px;
      display: flex;
      flex-direction: column;
      gap: 12px;
      min-height: 210px;
      max-height: 330px;
    }
    .empty-stream {
      text-align: center;
      color: #94a3b8;
      padding: 28px 16px;
      font-size: 0.88rem;
    }
    .sub-hint { font-size: 0.78rem; color: #64748b; margin-top: 6px; }

    .sub-bubble {
      max-width: 88%;
      padding: 12px 14px;
      border-radius: 16px;
      background: rgba(255, 255, 255, 0.09);
      border: 1px solid rgba(255, 255, 255, 0.12);
    }
    .sub-bubble.from-customer {
      align-self: flex-end;
      background: rgba(99, 102, 241, 0.26);
      border-color: rgba(129, 140, 248, 0.42);
    }
    .sub-bubble.from-partner {
      align-self: flex-start;
      background: rgba(16, 185, 129, 0.16);
      border-color: rgba(52, 211, 153, 0.32);
    }
    .sub-meta {
      display: flex;
      align-items: center;
      justify-content: space-between;
      gap: 8px;
      margin-bottom: 6px;
      flex-wrap: wrap;
    }
    .sub-speaker { font-size: 0.72rem; font-weight: 700; color: #c7d2fe; }
    .sub-actions { display: flex; align-items: center; gap: 6px; }
    .trigger-chip {
      font-size: 0.68rem;
      font-weight: 700;
      padding: 2px 7px;
      border-radius: 999px;
      background: rgba(239, 68, 68, 0.3);
      color: #fecaca;
    }
    .tts-btn {
      background: rgba(255, 255, 255, 0.12);
      color: #e2e8f0;
      border: none;
      border-radius: 999px;
      padding: 2px 8px;
      font-size: 0.7rem;
      cursor: pointer;
    }
    .sub-original { font-size: 0.92rem; font-weight: 500; color: #e2e8f0; }
    .sub-divider { font-size: 0.68rem; color: #94a3b8; margin: 5px 0 3px; text-transform: uppercase; letter-spacing: 0.04em; }
    .sub-translated { font-size: 0.98rem; font-weight: 700; color: #ffffff; }
    .sub-gloss { font-size: 0.72rem; color: #a5b4fc; margin-top: 4px; font-style: italic; }

    .composer-area {
      padding: 12px 20px;
      background: rgba(15, 23, 42, 0.55);
      border-top: 1px solid rgba(255, 255, 255, 0.08);
    }
    .speaker-switcher {
      display: flex;
      align-items: center;
      gap: 6px;
      flex-wrap: wrap;
      margin-bottom: 8px;
    }
    .switch-label { font-size: 0.72rem; color: #94a3b8; font-weight: 600; }
    .role-pill {
      padding: 4px 10px;
      border-radius: 999px;
      border: 1px solid rgba(255, 255, 255, 0.16);
      background: transparent;
      color: #cbd5e1;
      font-size: 0.74rem;
      font-weight: 600;
      cursor: pointer;
    }
    .role-pill.active {
      background: #4f46e5;
      color: #fff;
      border-color: #818cf8;
    }
    .demo-trigger-btn, .demo-cod-btn {
      margin-left: auto;
      padding: 4px 9px;
      border-radius: 8px;
      border: none;
      font-size: 0.72rem;
      font-weight: 700;
      cursor: pointer;
    }
    .demo-trigger-btn { background: rgba(239, 68, 68, 0.25); color: #fecaca; }
    .demo-cod-btn { margin-left: 4px; background: rgba(245, 158, 11, 0.25); color: #fde68a; }

    .quick-chips {
      display: flex;
      gap: 6px;
      overflow-x: auto;
      padding-bottom: 8px;
    }
    .q-chip {
      white-space: nowrap;
      padding: 6px 11px;
      border-radius: 999px;
      background: rgba(255, 255, 255, 0.1);
      color: #e2e8f0;
      border: 1px solid rgba(255, 255, 255, 0.14);
      font-size: 0.76rem;
      cursor: pointer;
    }
    .q-chip:hover { background: rgba(99, 102, 241, 0.35); }

    .voice-input-row {
      display: flex;
      gap: 8px;
      margin-top: 4px;
    }
    .mic-btn {
      padding: 9px 13px;
      border-radius: 12px;
      border: none;
      background: rgba(99, 102, 241, 0.3);
      color: #fff;
      font-weight: 700;
      font-size: 0.8rem;
      cursor: pointer;
      white-space: nowrap;
    }
    .mic-btn.listening {
      background: #ef4444;
      animation: pulse-green 1.4s infinite;
    }
    .voice-input {
      flex: 1;
      border-radius: 12px;
      border: 1px solid rgba(255, 255, 255, 0.18);
      background: rgba(255, 255, 255, 0.08);
      color: #fff;
      padding: 9px 12px;
      font-size: 0.85rem;
      outline: none;
    }
    .voice-input::placeholder { color: #94a3b8; }
    .send-voice-btn {
      padding: 9px 14px;
      border-radius: 12px;
      border: none;
      background: linear-gradient(135deg, #10b981, #059669);
      color: #fff;
      font-weight: 700;
      font-size: 0.8rem;
      cursor: pointer;
      white-space: nowrap;
    }

    .call-controls {
      display: flex;
      justify-content: space-around;
      padding: 14px 20px 18px;
      background: rgba(15, 23, 42, 0.8);
    }
    .ctrl-btn {
      display: flex;
      flex-direction: column;
      align-items: center;
      gap: 5px;
      background: none;
      border: none;
      color: #cbd5e1;
      font-size: 0.72rem;
      font-weight: 600;
      cursor: pointer;
    }
    .ctrl-icon {
      width: 46px;
      height: 46px;
      border-radius: 50%;
      background: rgba(255, 255, 255, 0.12);
      display: flex;
      align-items: center;
      justify-content: center;
      font-size: 1.15rem;
    }
    .ctrl-speaker .ctrl-icon {
      background: linear-gradient(135deg, #6366f1, #10b981);
      box-shadow: 0 0 22px rgba(99, 102, 241, 0.45);
    }
    .ctrl-muted .ctrl-icon, .ctrl-off .ctrl-icon {
      background: rgba(245, 158, 11, 0.25);
    }
    .ctrl-end .ctrl-icon {
      background: linear-gradient(135deg, #ef4444, #dc2626);
      box-shadow: 0 0 22px rgba(239, 68, 68, 0.45);
    }

    .summary-overlay {
      position: absolute;
      inset: 0;
      background: rgba(15, 23, 42, 0.9);
      display: flex;
      align-items: center;
      justify-content: center;
      padding: 20px;
    }
    .summary-card {
      background: #fff;
      color: #0f172a;
      border-radius: 20px;
      padding: 24px;
      max-width: 480px;
      width: 100%;
    }
    .summary-badge {
      display: inline-block;
      background: #eef2ff;
      color: #4338ca;
      font-weight: 700;
      font-size: 0.75rem;
      padding: 4px 10px;
      border-radius: 999px;
      margin-bottom: 10px;
    }
    .summary-card h3 { margin: 0 0 4px; font-size: 1.1rem; }
    .summary-lang { margin: 0 0 14px; color: #64748b; font-size: 0.82rem; font-weight: 600; }
    .summary-text {
      background: #f8fafc;
      border: 1px solid #e2e8f0;
      border-radius: 12px;
      padding: 14px;
      font-family: inherit;
      font-size: 0.85rem;
      line-height: 1.55;
      white-space: pre-wrap;
      margin: 0 0 16px;
    }
    @media (max-width: 640px) {
      .lang-bar { grid-template-columns: 1fr 1fr; }
      .lang-arrow { display: none; }
    }
  `]
})
export class CallOverlayComponent implements OnInit, OnChanges, OnDestroy {
  private api = inject(ApiService);
  private realtime = inject(RealtimeService);
  readonly speech = inject(SpeechService);
  readonly webrtc = inject(WebRtcService);

  @Input({ required: true }) session!: CallSession;
  @Input({ required: true }) order!: DeliveryOrder;
  @Input() customer?: User;
  @Input() partner?: User;
  @Input() viewerRole: 'CUSTOMER' | 'PARTNER' = 'CUSTOMER';
  @Input() languages: SupportedLanguage[] = FALLBACK_LANGUAGES;
  @Output() closed = new EventEmitter<void>();

  readonly customerLang = signal('ta-IN');
  readonly partnerLang = signal('hi-IN');
  readonly autoDetect = signal(true);
  readonly activeSpeakerRole = signal<'CUSTOMER' | 'PARTNER'>('CUSTOMER');
  readonly transcripts = signal<CallTranscript[]>([]);
  readonly quickPhrases = signal<QuickPhrase[]>([]);
  readonly sending = signal(false);
  readonly ending = signal(false);
  readonly escalationBanner = signal<string | null>(null);
  readonly callEndedSummary = signal<string | null>(null);
  readonly elapsedSeconds = signal(0);

  typedUtterance = '';
  readonly waveBars = [14, 24, 18, 30, 22, 34, 20, 28, 16, 26, 18, 14];

  private unsubSubtitles: (() => void) | null = null;
  private unsubEvents: (() => void) | null = null;
  private timerHandle: any = null;

  ngOnInit(): void {
    this.customerLang.set(this.session.customerLanguage || 'ta-IN');
    this.partnerLang.set(this.session.partnerLanguage || 'hi-IN');
    this.autoDetect.set(this.session.autoDetectEnabled ?? true);
    this.activeSpeakerRole.set(this.viewerRole);

    this.loadQuickPhrases();
    this.loadExistingTranscripts();

    this.webrtc.joinSession(this.session.sessionCode, this.viewerRole === 'CUSTOMER');

    this.unsubSubtitles = this.realtime.subscribe(`/topic/calls/${this.session.sessionCode}/subtitles`, (payload: any) => {
      const t: CallTranscript | undefined = payload?.transcript;
      if (t) {
        this.transcripts.update(list => list.some(x => x.id === t.id) ? list : [...list, t]);
        if (payload.session) {
          this.session = payload.session;
        }
        if (payload.escalationAlert) {
          this.escalationBanner.set(payload.escalationAlert.triggerType);
        }
        // Automatically speak the translated text via TTS!
        this.speech.speak(t.translatedText, t.targetLanguage);
      }
    });

    this.unsubEvents = this.realtime.subscribe(`/topic/calls/${this.session.sessionCode}/events`, (evt: any) => {
      if (evt?.type === 'LANGUAGES_UPDATED' && evt.session) {
        const prevCust = this.customerLang();
        const prevPart = this.partnerLang();
        this.customerLang.set(evt.session.customerLanguage);
        this.partnerLang.set(evt.session.partnerLanguage);
        this.autoDetect.set(evt.session.autoDetectEnabled);
        this.loadQuickPhrases();
        if (prevCust !== evt.session.customerLanguage) {
          this.retranslateSubtitlesForRole('CUSTOMER', evt.session.customerLanguage);
        }
        if (prevPart !== evt.session.partnerLanguage) {
          this.retranslateSubtitlesForRole('PARTNER', evt.session.partnerLanguage);
        }
      } else if (evt?.type === 'CALL_ENDED' && evt.session?.aiSummary && !this.callEndedSummary()) {
        this.callEndedSummary.set(evt.session.aiSummary);
      }
    });

    this.timerHandle = setInterval(() => {
      this.elapsedSeconds.update(v => v + 1);
    }, 1000);
  }

  ngOnChanges(changes: SimpleChanges): void {
    if (changes['viewerRole'] && !changes['viewerRole'].firstChange) {
      this.activeSpeakerRole.set(this.viewerRole);
      this.loadQuickPhrases();
    }
  }

  ngOnDestroy(): void {
    this.unsubSubtitles?.();
    this.unsubEvents?.();
    if (this.timerHandle) clearInterval(this.timerHandle);
    this.speech.stopListening();
    this.speech.stopSpeaking();
    this.webrtc.leaveSession();
  }

  formattedTimer(): string {
    const total = this.elapsedSeconds();
    const m = Math.floor(total / 60).toString().padStart(2, '0');
    const s = (total % 60).toString().padStart(2, '0');
    return `${m}:${s}`;
  }

  activeSpeakerLang(): string {
    return this.activeSpeakerRole() === 'CUSTOMER' ? this.customerLang() : this.partnerLang();
  }

  getLangName(code: string): string {
    const found = this.languages.find(l => l.code === code);
    return found ? found.name : code;
  }

  setSpeakerRole(role: 'CUSTOMER' | 'PARTNER'): void {
    this.activeSpeakerRole.set(role);
    this.speech.stopListening();
    this.loadQuickPhrases();
  }

  onLangChange(role: 'CUSTOMER' | 'PARTNER', newLang: string): void {
    if (role === 'CUSTOMER') {
      this.customerLang.set(newLang);
    } else {
      this.partnerLang.set(newLang);
    }
    this.api.updateCallLanguages(this.session.sessionCode, {
      customerLanguage: this.customerLang(),
      partnerLanguage: this.partnerLang(),
      autoDetectEnabled: this.autoDetect()
    }).subscribe();
    this.loadQuickPhrases();
    this.retranslateSubtitlesForRole(role, newLang);
  }

  private retranslateSubtitlesForRole(receiverRole: 'CUSTOMER' | 'PARTNER', newTargetLang: string): void {
    // Messages spoken by PARTNER are translated for CUSTOMER; messages spoken by CUSTOMER are translated for PARTNER
    const senderToRetranslate = receiverRole === 'CUSTOMER' ? 'PARTNER' : 'CUSTOMER';
    const matching = this.transcripts().filter(t => t.speakerRole === senderToRetranslate);
    if (!matching.length) return;

    const payload = matching.map(t => ({
      id: t.id,
      text: t.originalText,
      sourceLanguage: t.detectedLanguage
    }));

    this.api.translateBatch(newTargetLang, payload).subscribe({
      next: (results) => {
        const byId = new Map(results.map(r => [r.id, r]));
        this.transcripts.update(list =>
          list.map(t => {
            const hit = byId.get(t.id);
            return hit ? { ...t, targetLanguage: hit.targetLanguage, translatedText: hit.translatedText } : t;
          })
        );
      },
      error: () => {}
    });
  }

  toggleAutoDetect(): void {
    this.autoDetect.update(v => !v);
    this.api.updateCallLanguages(this.session.sessionCode, {
      autoDetectEnabled: this.autoDetect()
    }).subscribe();
  }

  toggleMic(): void {
    if (this.speech.isListening()) {
      this.speech.stopListening();
    } else {
      this.speech.startListening(this.activeSpeakerLang(), (spokenText) => {
        this.sendSpokenText(spokenText);
      });
    }
  }

  toggleSpeaker(): void {
    this.speech.speakerEnabled.update(v => !v);
    if (!this.speech.speakerEnabled()) {
      this.speech.stopSpeaking();
    }
  }

  submitTypedSpeech(): void {
    const clean = this.typedUtterance.trim();
    if (!clean) return;
    this.typedUtterance = '';
    this.sendSpokenText(clean);
  }

  sendSpokenText(text: string): void {
    if (!text.trim() || this.sending()) return;
    this.sending.set(true);
    const role = this.activeSpeakerRole();
    const speakerName = role === 'CUSTOMER'
      ? (this.customer?.name || 'Priya Sundaram')
      : (this.partner?.name || 'Ravi Kumar');

    this.api.sendUtterance(this.session.sessionCode, {
      speakerRole: role,
      speakerName,
      text,
      sourceLanguage: role === 'CUSTOMER' ? this.customerLang() : this.partnerLang(),
      targetLanguage: role === 'CUSTOMER' ? this.partnerLang() : this.customerLang(),
      autoDetect: this.autoDetect()
    }).subscribe({
      next: (res) => {
        // Fallback push in case WebSocket is delayed
        if (res?.transcript) {
          this.transcripts.update(list => list.some(x => x.id === res.transcript.id) ? list : [...list, res.transcript]);
          if (res.session) this.session = res.session;
          if (res.escalationAlert) this.escalationBanner.set(res.escalationAlert.triggerType);
          if (!this.realtime.connected()) {
            this.speech.speak(res.transcript.translatedText, res.transcript.targetLanguage);
          }
        }
        this.sending.set(false);
      },
      error: () => this.sending.set(false)
    });
  }

  simulateEscalationUtterance(): void {
    this.activeSpeakerRole.set('CUSTOMER');
    const samples: Record<string, string> = {
      'ta-IN': 'என் ஆர்டர் எங்கே? ரொம்ப லேட் ஆகுது, கேன்சல் செய்து ரீஃபண்ட் கொடுங்கள்!',
      'hi-IN': 'मेरा ऑर्डर कहाँ है? बहुत देर हो गई है, इसे कैंसल करो और रिफंड दो!',
      'te-IN': 'నా ఆర్డర్ ఎక్కడ ఉంది? చాలా ఆలస్యం అయింది, క్యాన్సిల్ చేసి రిఫండ్ ఇవ్వండి!',
      'kn-IN': 'ನನ್ನ ಆರ್ಡರ್ ಎಲ್ಲಿದೆ? ತುಂಬಾ ತಡವಾಗಿದೆ, ಕ್ಯಾನ್ಸಲ್ ಮಾಡಿ ರೀಫಂಡ್ ಕೊಡಿ!',
      'ml-IN': 'എന്റെ ഓർഡർ എവിടെ? വളരെ വൈകി, ക്യാൻസൽ ചെയ്ത് റീഫണ്ട് തരൂ!',
      'bn-IN': 'আমার অর্ডার কোথায়? অনেক দেরি হয়ে গেছে, ক্যানসেল করে রিফান্ড দিন!',
      'mr-IN': 'माझी ऑर्डर कुठे आहे? खूप उशीर झाला आहे, कॅन्सल करा आणि रिफंड द्या!',
      'en-IN': 'Where is my order? It is very late, cancel it and give me a refund!'
    };
    this.sendSpokenText(samples[this.customerLang()] || samples['en-IN']);
  }

  simulateCodComplianceUtterance(): void {
    this.activeSpeakerRole.set('PARTNER');
    const samples: Record<string, string> = {
      'hi-IN': 'आपकी कैश ऑन डिलीवरी राशि ₹345 है। मैं UPI QR या पेमेंट लिंक भेज सकता हूँ।',
      'ta-IN': 'உங்கள் கேஷ் ஆன் டெலிவரி தொகை ₹345. நான் UPI QR அல்லது பேமெண்ட் லிங்க் அனுப்பலாம்.',
      'te-IN': 'మీ క్యాష్ ఆన్ డెలివరీ మొత్తం ₹345. నేను UPI QR లేదా పేమెంట్ లింక్ పంపగలను.',
      'kn-IN': 'ನಿಮ್ಮ ಕ್ಯಾಶ್ ಆನ್ ಡೆಲಿವರಿ ಮೊತ್ತ ₹345. ನಾನು UPI QR ಅಥವಾ ಪೇಮೆಂಟ್ ಲಿಂಕ್ ಕಳುಹಿಸಬಹುದು.',
      'ml-IN': 'നിങ്ങളുടെ ക്യാഷ് ഓൺ ഡെലിവറി തുക ₹345 ആണ്. എനിക്ക് UPI QR അല്ലെങ്കിൽ പേയ്‌മെന്റ് ലിങ്ക് അയയ്ക്കാം.',
      'bn-IN': 'আপনার ক্যাশ অন ডেলিভারি পরিমাণ ₹345। আমি UPI QR বা পেমেন্ট লিঙ্ক পাঠাতে পারি।',
      'mr-IN': 'तुमची कॅश ऑन डिलिव्हरी रक्कम ₹345 आहे. मी UPI QR किंवा पेमेंट लिंक पाठवू शकतो.',
      'en-IN': 'Your Cash on Delivery amount is ₹345. I can share a UPI QR or payment link.'
    };
    this.sendSpokenText(samples[this.partnerLang()] || samples['en-IN']);
  }

  replayTts(t: CallTranscript): void {
    this.speech.speak(t.translatedText, t.targetLanguage);
  }

  endCall(): void {
    if (this.ending()) return;
    this.ending.set(true);
    this.speech.stopListening();
    this.api.endCall(this.session.sessionCode).subscribe({
      next: (res) => {
        this.ending.set(false);
        this.callEndedSummary.set(res.session.aiSummary || 'Call ended cleanly.');
      },
      error: () => {
        this.ending.set(false);
        this.closed.emit();
      }
    });
  }

  private loadQuickPhrases(): void {
    this.api.getQuickPhrases(this.activeSpeakerRole(), this.activeSpeakerLang()).subscribe({
      next: (phrases) => this.quickPhrases.set(phrases),
      error: () => {}
    });
  }

  private loadExistingTranscripts(): void {
    this.api.getCallTranscripts(this.session.sessionCode).subscribe({
      next: (list) => this.transcripts.set(list),
      error: () => {}
    });
  }
}
