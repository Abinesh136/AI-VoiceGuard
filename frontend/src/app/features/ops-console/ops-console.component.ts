import { Component, OnDestroy, OnInit, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ApiService } from '../../core/api.service';
import { RealtimeService } from '../../core/realtime.service';
import { SpeechService } from '../../core/speech.service';
import {
  CodCollection,
  EscalationAlert,
  FALLBACK_LANGUAGES,
  InboundTicket,
  OpsOverview,
  SupportedLanguage
} from '../../core/models';

@Component({
  selector: 'app-ops-console',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <div class="ops-wrap">
      <!-- Top Header -->
      <div class="ops-header">
        <div>
          <div class="live-row">
            <span class="live-dot"></span>
            <span class="live-txt">LIVE CONVOZEN INTELLIGENCE ENGINE</span>
            <span class="pill pill-brand">8 Indian Languages Active</span>
          </div>
          <h1>QuickVaani AI Operations & ConvoZen Console</h1>
        </div>
        <button type="button" class="btn btn-outline btn-sm" (click)="refreshAll()">↻ Sync Live Data</button>
      </div>

      <!-- Top 4 KPI Cards (Matches Approved Mockup 3) -->
      @if (overview(); as ov) {
        <div class="kpi-grid">
          <div class="card kpi-card">
            <div class="kpi-label">Active Multilingual Calls</div>
            <div class="kpi-value">{{ ov.kpis.activeCalls }} Live</div>
            <div class="kpi-sub">{{ ov.kpis.totalCalls }} total calls logged in MySQL</div>
          </div>

          <div class="card kpi-card kpi-risk">
            <div class="kpi-label">Escalation Risk Alerts</div>
            <div class="kpi-value">{{ ov.kpis.openEscalations }} High Risk</div>
            <div class="kpi-sub">
              <span class="pill pill-danger">{{ ov.kpis.openEscalations > 0 ? 'Action Needed' : 'All Handled' }}</span>
            </div>
          </div>

          <div class="card kpi-card">
            <div class="kpi-label">COD Collections Verified</div>
            <div class="kpi-value">₹{{ ov.kpis.totalCodVerified }} • {{ ov.kpis.avgComplianceScore }}%</div>
            <div class="kpi-sub"><span class="pill pill-emerald">Compliance Guardrails ON</span></div>
          </div>

          <div class="card kpi-card">
            <div class="kpi-label">Inbound AI Resolution Rate</div>
            <div class="kpi-value">{{ ov.kpis.inboundResolutionRate }}%</div>
            <div class="kpi-sub">Instant multilingual auto-resolution</div>
          </div>
        </div>

        <!-- Middle 2-Column Grid: Test Case 1 (Escalation Monitoring) & Test Case 2 (COD Collections) -->
        <div class="mid-grid">
          <!-- Reference Test Case 1: Escalation Monitoring -->
          <section class="card ops-panel">
            <div class="panel-head">
              <div>
                <h3>1. Escalation Monitoring</h3>
                <p>convozen.ai/use-cases/escalation-monitoring</p>
              </div>
              <span class="pill pill-danger">High Risk • Live</span>
            </div>

            @if (selectedEscalation(); as esc) {
              <!-- Sentiment Trend SVG -->
              <div class="trend-card">
                <div class="trend-top">
                  <span>Live Sentiment Trend (#{{ esc.orderCode }})</span>
                  <span class="drop-pill">Sentiment: {{ esc.sentimentScore | number:'1.2-2' }}</span>
                </div>
                <svg viewBox="0 0 420 82" class="trend-svg">
                  <defs>
                    <linearGradient id="sentGrad" x1="0" y1="0" x2="1" y2="0">
                      <stop offset="0%" stop-color="#10b981" />
                      <stop offset="55%" stop-color="#f59e0b" />
                      <stop offset="100%" stop-color="#ef4444" />
                    </linearGradient>
                  </defs>
                  <path d="M10 34 Q90 14 170 30 T260 32 Q315 62 410 68" fill="none" stroke="url(#sentGrad)" stroke-width="3.5" stroke-linecap="round" />
                  <circle cx="260" cy="32" r="5" fill="#6366f1" />
                  <circle cx="408" cy="68" r="6" fill="#ef4444" />
                </svg>
              </div>

              <!-- Multilingual Utterance Card -->
              <div class="transcript-box">
                <div class="tb-head">
                  <span>Live Transcript ({{ getLangName(esc.detectedLanguage) }} → English)</span>
                  <button type="button" class="mini-btn" (click)="speech.speak(esc.utteranceExcerpt, esc.detectedLanguage)">🔊 Hear Original</button>
                </div>
                <div class="tb-orig">{{ esc.utteranceExcerpt }}</div>
                <div class="tb-en">EN: {{ esc.englishExcerpt }}</div>
                <div class="trigger-row">
                  @for (tag of esc.triggerType.split('+'); track tag) {
                    <span class="pill pill-danger">{{ tag.trim() }}</span>
                  }
                </div>
              </div>

              <div class="context-box">
                <div><strong>Full Context Transfer:</strong> {{ esc.contextSummary }}</div>
                <div style="margin-top:6px"><strong>Next-Best-Action:</strong> {{ esc.nextBestAction }}</div>
              </div>

              <div class="handoff-row">
                @if (esc.handoffStatus === 'OPEN') {
                  <button type="button" class="btn handoff-btn" (click)="handoff(esc)">
                    Handoff to Human Supervisor with Full Context →
                  </button>
                } @else {
                  <div class="handed-pill">
                    ✓ {{ esc.handoffStatus }} • {{ esc.assignedSupervisor || 'Supervisor Assigned' }}
                  </div>
                  @if (esc.handoffStatus === 'HANDED_OFF') {
                    <button type="button" class="btn btn-emerald btn-sm" (click)="resolve(esc)">Mark Resolved</button>
                  }
                }
              </div>
            }

            <!-- Alert Queue Selector -->
            @if (ov.escalations.length > 1) {
              <div class="alert-tabs">
                @for (a of ov.escalations; track a.id) {
                  <button type="button" class="a-tab" [class.active]="selectedEscalation()?.id === a.id" (click)="selectedEscalation.set(a)">
                    #{{ a.orderCode }} • {{ a.handoffStatus }}
                  </button>
                }
              </div>
            }
          </section>

          <!-- Reference Test Case 2: Collections & COD Compliance Guardrails -->
          <section class="card ops-panel">
            <div class="panel-head">
              <div>
                <h3>2. Collections & COD Compliance Guardrails</h3>
                <p>convozen.ai/use-cases/collections</p>
              </div>
              @if (selectedCod(); as cod) {
                <span class="pill" [class.pill-emerald]="cod.complianceViolations === 0" [class.pill-danger]="cod.complianceViolations > 0">
                  {{ cod.complianceViolations === 0 ? 'Zero Compliance Violations' : cod.complianceViolations + ' Violation(s)' }}
                </span>
              }
            </div>

            <div class="cod-tabs">
              @for (c of ov.collections; track c.id) {
                <button type="button" class="a-tab" [class.active]="selectedCod()?.id === c.id" (click)="selectedCod.set(c)">
                  #{{ c.orderCode }} (₹{{ c.amount }} • {{ c.paymentStatus }})
                </button>
              }
            </div>

            @if (selectedCod(); as cod) {
              <div class="guardrail-list">
                <div class="gr-item" [class.ok]="cod.politeGreetingVerified">
                  <span class="gr-icon">{{ cod.politeGreetingVerified ? '✓' : '○' }}</span>
                  <div>
                    <strong>Polite Greeting & Script Disclosure</strong>
                    <div class="gr-sub">{{ cod.politeGreetingVerified ? 'Verified in regional language' : 'Awaiting rider greeting' }}</div>
                  </div>
                </div>

                <div class="gr-item" [class.ok]="cod.amountDisclosedVerified">
                  <span class="gr-icon">{{ cod.amountDisclosedVerified ? '✓' : '○' }}</span>
                  <div>
                    <strong>Exact COD Amount Confirmed (₹{{ cod.amount }})</strong>
                    <div class="gr-sub">{{ cod.amountDisclosedVerified ? 'Invoice total transparently disclosed' : 'Pending confirmation' }}</div>
                  </div>
                </div>

                <div class="gr-item" [class.ok]="cod.upiOrReceiptOffered">
                  <span class="gr-icon">{{ cod.upiOrReceiptOffered ? '✓' : '○' }}</span>
                  <div>
                    <strong>UPI Payment Link / Digital Receipt Sent</strong>
                    <div class="gr-sub">{{ cod.upiLink ? cod.upiLink : 'Click below to dispatch instant UPI link' }}</div>
                  </div>
                </div>

                <div class="gr-item" [class.ok]="cod.ptpOrPaymentLogged">
                  <span class="gr-icon">{{ cod.ptpOrPaymentLogged ? '✓' : '○' }}</span>
                  <div>
                    <strong>Promise-to-Pay / Payment Status Logged</strong>
                    <div class="gr-sub">{{ cod.ptpTime || cod.notes || 'Pending payment completion' }}</div>
                  </div>
                </div>
              </div>

              <div class="score-bar-wrap">
                <div class="score-meta">
                  <span>Compliance Score</span>
                  <strong>{{ cod.complianceScore }}%</strong>
                </div>
                <div class="score-track">
                  <div class="score-fill" [style.width.%]="cod.complianceScore"></div>
                </div>
              </div>

              <div class="cod-action-bar">
                <button type="button" class="btn btn-amber btn-sm" (click)="triggerCodUpi(cod.orderId)">Send UPI Link</button>
                <button type="button" class="btn btn-outline btn-sm" (click)="triggerCodPtp(cod.orderId)">Log PTP</button>
                <button type="button" class="btn btn-emerald btn-sm" (click)="triggerCodPaid(cod.orderId)">Verify Paid</button>
                <button type="button" class="btn btn-danger btn-sm" (click)="triggerCodDispute(cod.orderId)">Simulate Dispute</button>
              </div>
            }
          </section>
        </div>

        <!-- Bottom Panel: Reference Test Case 3 (Inbound Multilingual AI Support Queue) -->
        <section class="card ops-panel">
          <div class="panel-head">
            <div>
              <h3>3. Inbound Multilingual AI Support Queue</h3>
              <p>convozen.ai/use-cases/inbound • Auto-detects 8 Indian languages + Hinglish/Tanglish code-switching</p>
            </div>
          </div>

          <!-- Quick Live Inbound Tester -->
          <form class="inbound-sim-row" (ngSubmit)="submitSimInbound()">
            <select class="select sim-lang" [(ngModel)]="simLang" name="simLang">
              @for (l of languages(); track l.code) {
                <option [value]="l.code">{{ l.name }} ({{ l.nativeName }})</option>
              }
            </select>
            <input class="input" [(ngModel)]="simQuery" name="simQuery" placeholder="Test an inbound query in Tamil, Hindi, Telugu, Kannada, Malayalam, Bengali, Marathi or English..." />
            <button type="submit" class="btn btn-primary btn-sm" [disabled]="simLoading() || !simQuery.trim()">
              {{ simLoading() ? 'Routing...' : 'Run Inbound AI' }}
            </button>
          </form>

          <div class="table-wrap">
            <table class="inbound-table">
              <thead>
                <tr>
                  <th>Query / Ticket</th>
                  <th>Auto-Detected Language</th>
                  <th>AI Intent</th>
                  <th>Routed Team</th>
                  <th>Status</th>
                  <th>AI Localized Reply</th>
                </tr>
              </thead>
              <tbody>
                @for (t of ov.inboundTickets; track t.id) {
                  <tr>
                    <td>
                      <strong>#{{ t.ticketCode }}</strong>
                      <div class="tbl-sub">{{ t.originalQuery }}</div>
                    </td>
                    <td><span class="pill pill-slate">{{ getLangName(t.detectedLanguage) }}</span></td>
                    <td><span class="intent-txt">{{ t.detectedIntent.replaceAll('_', ' ') }}</span></td>
                    <td>{{ t.routedTeam }}</td>
                    <td>
                      <span class="pill"
                        [class.pill-emerald]="t.resolutionStatus === 'AI_RESOLVED'"
                        [class.pill-brand]="t.resolutionStatus === 'SMART_ROUTED'"
                        [class.pill-danger]="t.resolutionStatus === 'ESCALATED'">
                        {{ t.resolutionStatus.replace('_', ' ') }}
                      </span>
                    </td>
                    <td>
                      <div class="reply-cell">
                        <span>{{ t.aiResponseLocalized }}</span>
                        <button type="button" class="mini-btn" (click)="speech.speak(t.aiResponseLocalized, t.detectedLanguage)">🔊</button>
                      </div>
                    </td>
                  </tr>
                }
              </tbody>
            </table>
          </div>
        </section>
      }
    </div>
  `,
  styles: [`
    .ops-wrap { display: flex; flex-direction: column; gap: 20px; }
    .ops-header { display: flex; justify-content: space-between; align-items: flex-end; gap: 12px; flex-wrap: wrap; }
    .live-row { display: flex; align-items: center; gap: 8px; margin-bottom: 4px; }
    .live-txt { font-size: 0.72rem; font-weight: 800; color: var(--emerald-dark); letter-spacing: 0.05em; }
    .ops-header h1 { margin: 0; font-size: 1.5rem; font-weight: 800; letter-spacing: -0.02em; }

    .kpi-grid { display: grid; grid-template-columns: repeat(4, 1fr); gap: 14px; }
    .kpi-card { padding: 18px; }
    .kpi-label { font-size: 0.8rem; font-weight: 600; color: var(--text-muted); }
    .kpi-value { font-size: 1.55rem; font-weight: 800; margin: 6px 0; color: var(--text-primary); }
    .kpi-risk .kpi-value { color: var(--danger-dark); }
    .kpi-sub { font-size: 0.76rem; color: var(--text-secondary); }

    .mid-grid { display: grid; grid-template-columns: 1.15fr 1fr; gap: 18px; }
    .ops-panel { padding: 20px; display: flex; flex-direction: column; gap: 14px; }
    .panel-head { display: flex; justify-content: space-between; align-items: flex-start; gap: 10px; }
    .panel-head h3 { margin: 0; font-size: 1.05rem; font-weight: 800; }
    .panel-head p { margin: 3px 0 0; font-size: 0.76rem; color: var(--text-muted); }

    .trend-card { padding: 12px 14px; border-radius: 14px; background: var(--bg-subtle); border: 1px solid var(--border); }
    .trend-top { display: flex; justify-content: space-between; align-items: center; font-size: 0.78rem; font-weight: 700; margin-bottom: 6px; }
    .drop-pill { background: var(--danger-soft); color: var(--danger-dark); padding: 3px 9px; border-radius: 999px; font-size: 0.72rem; }
    .trend-svg { width: 100%; height: 74px; display: block; }

    .transcript-box { padding: 12px 14px; border-radius: 14px; border: 1px solid var(--border); background: #fff; }
    .tb-head { display: flex; justify-content: space-between; align-items: center; font-size: 0.74rem; font-weight: 700; color: var(--text-muted); margin-bottom: 6px; }
    .tb-orig { font-size: 0.96rem; font-weight: 800; color: var(--text-primary); }
    .tb-en { font-size: 0.82rem; color: var(--text-secondary); margin-top: 4px; }
    .trigger-row { display: flex; flex-wrap: wrap; gap: 6px; margin-top: 10px; }

    .context-box {
      padding: 11px 14px;
      border-radius: 12px;
      background: #f8fafc;
      border-left: 3px solid var(--brand);
      font-size: 0.8rem;
      color: var(--text-secondary);
      line-height: 1.45;
    }

    .handoff-row { display: flex; align-items: center; gap: 10px; flex-wrap: wrap; }
    .handoff-btn {
      width: 100%;
      background: linear-gradient(90deg, #ef4444 0%, #6366f1 100%);
      color: #fff;
      padding: 13px 16px;
      border-radius: 12px;
      font-weight: 800;
    }
    .handed-pill {
      flex: 1;
      padding: 10px 14px;
      border-radius: 12px;
      background: var(--emerald-soft);
      color: var(--emerald-dark);
      font-weight: 700;
      font-size: 0.84rem;
    }

    .alert-tabs, .cod-tabs { display: flex; gap: 6px; flex-wrap: wrap; }
    .a-tab {
      border: 1px solid var(--border-strong);
      background: #fff;
      padding: 5px 10px;
      border-radius: 9px;
      font-size: 0.75rem;
      font-weight: 700;
      cursor: pointer;
    }
    .a-tab.active { background: var(--brand); color: #fff; border-color: var(--brand); }

    .guardrail-list { display: flex; flex-direction: column; gap: 9px; }
    .gr-item {
      display: flex;
      align-items: center;
      gap: 12px;
      padding: 11px 13px;
      border-radius: 13px;
      border: 1px solid var(--border);
      background: var(--bg-subtle);
      font-size: 0.84rem;
    }
    .gr-item.ok { background: #f0fdf4; border-color: #bbf7d0; }
    .gr-icon {
      width: 26px;
      height: 26px;
      border-radius: 50%;
      background: #e2e8f0;
      color: #64748b;
      display: flex;
      align-items: center;
      justify-content: center;
      font-weight: 800;
      flex-shrink: 0;
    }
    .gr-item.ok .gr-icon { background: var(--emerald); color: #fff; }
    .gr-sub { font-size: 0.73rem; color: var(--text-muted); margin-top: 2px; word-break: break-all; }

    .score-bar-wrap { margin-top: 2px; }
    .score-meta { display: flex; justify-content: space-between; font-size: 0.78rem; margin-bottom: 5px; }
    .score-track { height: 8px; background: #e2e8f0; border-radius: 999px; overflow: hidden; }
    .score-fill { height: 100%; background: linear-gradient(90deg, #10b981, #4f46e5); transition: width 0.3s ease; }

    .cod-action-bar { display: flex; flex-wrap: wrap; gap: 7px; }

    .inbound-sim-row { display: flex; gap: 8px; flex-wrap: wrap; }
    .sim-lang { max-width: 210px; }

    .table-wrap { overflow-x: auto; }
    .inbound-table { width: 100%; border-collapse: collapse; font-size: 0.84rem; }
    .inbound-table th {
      text-align: left;
      padding: 10px 12px;
      font-size: 0.74rem;
      color: var(--text-muted);
      border-bottom: 1.5px solid var(--border);
      text-transform: uppercase;
      letter-spacing: 0.03em;
    }
    .inbound-table td {
      padding: 12px;
      border-bottom: 1px solid var(--border);
      vertical-align: top;
    }
    .tbl-sub { font-size: 0.78rem; color: var(--text-secondary); margin-top: 2px; max-width: 240px; }
    .intent-txt { font-weight: 700; font-size: 0.78rem; color: var(--text-primary); }
    .reply-cell { display: flex; align-items: flex-start; gap: 8px; max-width: 290px; font-size: 0.78rem; color: var(--text-secondary); }
    .mini-btn {
      border: 1px solid var(--border-strong);
      background: #fff;
      border-radius: 8px;
      padding: 3px 8px;
      font-size: 0.72rem;
      font-weight: 700;
      cursor: pointer;
      flex-shrink: 0;
    }

    @media (max-width: 1080px) {
      .kpi-grid { grid-template-columns: repeat(2, 1fr); }
      .mid-grid { grid-template-columns: 1fr; }
    }
    @media (max-width: 600px) {
      .kpi-grid { grid-template-columns: 1fr; }
    }
  `]
})
export class OpsConsoleComponent implements OnInit, OnDestroy {
  private api = inject(ApiService);
  private realtime = inject(RealtimeService);
  readonly speech = inject(SpeechService);

  readonly languages = signal<SupportedLanguage[]>(FALLBACK_LANGUAGES);
  readonly overview = signal<OpsOverview | null>(null);
  readonly selectedEscalation = signal<EscalationAlert | null>(null);
  readonly selectedCod = signal<CodCollection | null>(null);
  readonly simLoading = signal(false);

  simLang = 'ta-IN';
  simQuery = '';

  private unsubs: Array<() => void> = [];

  ngOnInit(): void {
    this.api.getLanguages().subscribe({ next: langs => this.languages.set(langs), error: () => {} });
    this.refreshAll();

    this.unsubs.push(this.realtime.subscribe('/topic/ops/escalations', () => this.refreshAll()));
    this.unsubs.push(this.realtime.subscribe('/topic/ops/collections', () => this.refreshAll()));
    this.unsubs.push(this.realtime.subscribe('/topic/ops/inbound', () => this.refreshAll()));
  }

  ngOnDestroy(): void {
    this.unsubs.forEach(u => u());
  }

  refreshAll(): void {
    this.api.getOpsOverview().subscribe({
      next: (ov) => {
        this.overview.set(ov);
        if (ov.escalations.length) {
          const currEsc = this.selectedEscalation();
          this.selectedEscalation.set(
            (currEsc && ov.escalations.find(x => x.id === currEsc.id)) || ov.escalations[0]
          );
        }
        if (ov.collections.length) {
          const currCod = this.selectedCod();
          this.selectedCod.set(
            (currCod && ov.collections.find(x => x.id === currCod.id)) || ov.collections[0]
          );
        }
      },
      error: () => {}
    });
  }

  handoff(esc: EscalationAlert): void {
    this.api.handoffEscalation(esc.id).subscribe(() => this.refreshAll());
  }

  resolve(esc: EscalationAlert): void {
    this.api.resolveEscalation(esc.id).subscribe(() => this.refreshAll());
  }

  triggerCodUpi(orderId: number): void {
    this.api.sendCodUpi(orderId).subscribe(() => this.refreshAll());
  }

  triggerCodPtp(orderId: number): void {
    this.api.logCodPtp(orderId, 'Today on arrival').subscribe(() => this.refreshAll());
  }

  triggerCodPaid(orderId: number): void {
    this.api.markCodPaid(orderId, 'UPI').subscribe(() => this.refreshAll());
  }

  triggerCodDispute(orderId: number): void {
    this.api.flagCodDispute(orderId, 'Customer reported short-change / invoice mismatch').subscribe(() => this.refreshAll());
  }

  submitSimInbound(): void {
    const q = this.simQuery.trim();
    if (!q || this.simLoading()) return;
    this.simLoading.set(true);
    this.api.submitInboundQuery({
      customerName: 'Live Demo Customer',
      orderCode: 'QD-4821',
      queryText: q,
      preferredLanguage: this.simLang
    }).subscribe({
      next: (ticket) => {
        this.simQuery = '';
        this.simLoading.set(false);
        this.refreshAll();
        this.speech.speak(ticket.aiResponseLocalized, ticket.detectedLanguage);
      },
      error: () => this.simLoading.set(false)
    });
  }

  getLangName(code: string): string {
    return this.languages().find(l => l.code === code)?.name || code;
  }
}
