import { Component, Input, OnDestroy, OnInit, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ApiService } from '../../core/api.service';
import { RealtimeService } from '../../core/realtime.service';
import { SpeechService } from '../../core/speech.service';
import {
  CallSession,
  CallTranscript,
  EnrichedCall,
  EnrichedOrder,
  FALLBACK_LANGUAGES,
  QuickMessage,
  QuickPhrase,
  SupportedLanguage
} from '../../core/models';
import { CallOverlayComponent } from '../call-overlay/call-overlay.component';

@Component({
  selector: 'app-partner',
  standalone: true,
  imports: [CommonModule, FormsModule, CallOverlayComponent],
  template: `
    <div class="partner-layout" [class.compact]="compactMode">
      <!-- Left Column: Active Delivery Job & COD Collection (Matches Approved Mockup 2 Left) -->
      <section class="rider-shell card">
        @if (selectedOrder(); as item) {
          <!-- Emerald High-Contrast Rider Banner -->
          <div class="rider-banner">
            <div class="banner-top">
              <div>
                <div class="active-label"><span class="live-dot"></span> Active Delivery</div>
                <h2>#{{ item.order.orderCode }}</h2>
              </div>
              <select class="order-select" [ngModel]="item.order.id" (ngModelChange)="selectOrderById($event)">
                @for (o of orders(); track o.order.id) {
                  <option [ngValue]="o.order.id">#{{ o.order.orderCode }} ({{ o.order.paymentMode }})</option>
                }
              </select>
            </div>

            <div class="status-actions">
              <button type="button" class="status-btn" [class.active]="item.order.status === 'OUT_FOR_DELIVERY'" (click)="setOrderStatus('OUT_FOR_DELIVERY')">On Way</button>
              <button type="button" class="status-btn" [class.active]="item.order.status === 'ARRIVING'" (click)="setOrderStatus('ARRIVING')">At Main Gate</button>
              <button type="button" class="status-btn" [class.active]="item.order.status === 'DELIVERED'" (click)="setOrderStatus('DELIVERED')">✓ Delivered</button>
            </div>
          </div>

          <div class="rider-body">
            <!-- Language Bridge Bar (8 Indian Languages) -->
            <div class="bridge-grid">
              <div class="lang-pill-card">
                <label>My Language (8 Indian Languages)</label>
                <select class="select" [ngModel]="partnerLanguage()" (ngModelChange)="onPartnerLangChange($event)">
                  @for (lang of languages(); track lang.code) {
                    <option [value]="lang.code">{{ lang.name }} ({{ lang.nativeName }})</option>
                  }
                </select>
              </div>
              <div class="cust-lang-card">
                <span>Customer Speaks</span>
                <strong>{{ item.customer?.name || 'Priya S.' }} • {{ getLangLabel(item.customer?.preferredLanguage || 'ta-IN') }}</strong>
              </div>
            </div>

            <!-- Pickup & Drop Route Card -->
            <div class="route-card">
              <div class="route-point">
                <span class="pin pickup">●</span>
                <div>
                  <div class="pt-label">Pickup</div>
                  <div class="pt-val">{{ item.order.pickupAddress }}</div>
                </div>
              </div>
              <div class="route-divider"></div>
              <div class="route-point">
                <span class="pin drop">●</span>
                <div>
                  <div class="pt-label">Drop • OTP {{ item.order.deliveryOtp }}</div>
                  <div class="pt-val">{{ item.order.dropAddress }}</div>
                </div>
              </div>
              <div class="items-line">📦 {{ item.order.itemsSummary }}</div>
            </div>

            <!-- Prominent Amber COD Collection Banner (ConvoZen Test Case 2) -->
            @if (item.order.paymentMode === 'COD') {
              <div class="cod-banner" [class.paid]="item.order.codStatus === 'PAID'" [class.disputed]="item.order.codStatus === 'DISPUTED'">
                <div class="cod-top">
                  <div>
                    <div class="cod-title">
                      {{ item.order.codStatus === 'PAID' ? '✓ COD Collected' : '⚠ Collect ₹' + item.order.codAmount }}
                    </div>
                    <div class="cod-sub">Status: {{ item.order.codStatus.replace('_', ' ') }} • ConvoZen Collections Guardrail Active</div>
                  </div>
                  <span class="pill" [class.pill-emerald]="item.order.codStatus === 'PAID'" [class.pill-amber]="item.order.codStatus !== 'PAID' && item.order.codStatus !== 'DISPUTED'" [class.pill-danger]="item.order.codStatus === 'DISPUTED'">
                    {{ item.order.codStatus }}
                  </span>
                </div>
                <div class="cod-actions">
                  <button type="button" class="btn btn-amber btn-sm" (click)="sendUpiLink()">Send UPI Link</button>
                  <button type="button" class="btn btn-outline btn-sm" (click)="logPtp()">Log Promise-to-Pay</button>
                  <button type="button" class="btn btn-emerald btn-sm" (click)="markCodPaid()">Mark Paid</button>
                  <button type="button" class="btn btn-outline btn-sm" (click)="reportDispute()">Flag Dispute</button>
                </div>
              </div>
            }

            <!-- Large Thumb-Friendly Voice Assist Buttons (Translated to Customer Language) -->
            <div class="voice-assist">
              <div class="va-head">
                <span>Voice Assist (1-Tap Auto-Translated to Customer)</span>
                <span class="pill pill-brand">{{ getLangName(partnerLanguage()) }} → {{ getLangName(item.customer?.preferredLanguage || 'ta-IN') }}</span>
              </div>
              <div class="va-list">
                @for (qp of quickPhrases(); track qp.id) {
                  <button type="button" class="va-btn" (click)="sendVoiceAlert(qp.localized)">
                    <span class="va-icon">🔊</span>
                    <span class="va-text">{{ qp.localized }}</span>
                  </button>
                }
              </div>
            </div>

            <!-- Primary Indigo Call Customer CTA -->
            <button type="button" class="btn btn-primary call-btn" (click)="startCall()" [disabled]="startingCall()">
              <span>📞</span>
              <span>{{ startingCall() ? 'Connecting AI Voice...' : 'Call Customer (AI Translated)' }}</span>
            </button>

            <!-- Incoming Translated Quick Messages from Customer -->
            @if (quickMessages().length > 0) {
              <div class="incoming-msgs">
                <div class="va-head">
                  <span>Live Translated Delivery Messages ({{ getLangName(partnerLanguage()) }})</span>
                  @if (retranslatingMessages()) {
                    <span class="pill pill-brand">Updating...</span>
                  }
                </div>
                @for (qm of quickMessages().slice(0, 6); track qm.id) {
                  <div class="msg-row" [class.from-cust]="qm.senderRole === 'CUSTOMER'">
                    <div class="msg-meta">
                      <strong>{{ qm.senderName }}</strong>
                      <span>{{ getLangName(qm.sourceLanguage) }} → {{ getLangName(qm.targetLanguage) }}</span>
                      <button type="button" class="speak-pill" (click)="speech.speak(qm.translatedText, qm.targetLanguage)">🔊 Hear</button>
                    </div>
                    <div class="msg-trans">{{ qm.translatedText }}</div>
                    <div class="msg-orig">{{ qm.originalText }}</div>
                  </div>
                }
              </div>
            }
          </div>
        }
      </section>

      <!-- Right Column: Partner Call History & AI-Generated Call Summaries (Matches Approved Mockup 2 Right) -->
      @if (!compactMode) {
        <section class="card history-shell">
          <div class="hist-header">
            <div>
              <h3>Call History & AI Summary</h3>
              <p>Every multilingual delivery call automatically summarized with transcript replay</p>
            </div>
            <button type="button" class="btn btn-outline btn-sm" (click)="loadCallHistory()">Refresh</button>
          </div>

          <div class="hist-cards">
            @for (c of callHistory(); track c.session.id) {
              <div class="call-card" [class.expanded]="expandedCallId() === c.session.id">
                <div class="cc-top" (click)="toggleExpand(c.session.id)">
                  <div>
                    <div class="cc-title">{{ c.customer?.name || 'Customer' }} • #{{ c.order?.orderCode }}</div>
                    <div class="cc-langs">
                      <span class="pill pill-brand">{{ getLangName(c.session.partnerLanguage) }} ⇄ {{ getLangName(c.session.customerLanguage) }}</span>
                      <span class="cc-dur">{{ formatDur(c.session.durationSeconds) }}</span>
                    </div>
                  </div>
                  <span class="pill"
                    [class.pill-emerald]="c.session.outcomeTag === 'COD Paid' || c.session.outcomeTag === 'Resolved'"
                    [class.pill-danger]="c.session.outcomeTag === 'Escalated'"
                    [class.pill-amber]="c.session.outcomeTag === 'IN_PROGRESS'">
                    {{ c.session.outcomeTag || c.session.status }}
                  </span>
                </div>

                @if (expandedCallId() === c.session.id || $index === 0) {
                  <div class="ai-summary-box">
                    <div class="ai-sum-title">✨ AI-Generated Call Summary</div>
                    <pre class="ai-sum-body">{{ c.session.aiSummary || 'Call in progress — summary will generate automatically when call ends.' }}</pre>
                  </div>
                  <div class="cc-actions">
                    <button type="button" class="btn btn-outline btn-sm" (click)="loadTranscriptReplay(c.session.sessionCode)">
                      ▶ Replay Transcript ({{ c.transcriptCount }} turns)
                    </button>
                  </div>
                }
              </div>
            }
          </div>

          @if (replayedTranscripts().length > 0) {
            <div class="replay-box">
              <div class="replay-head">
                <strong>Transcript Replay ({{ replayedSessionCode() }})</strong>
                <button type="button" class="btn btn-outline btn-sm" (click)="replayedTranscripts.set([])">Close</button>
              </div>
              @for (t of replayedTranscripts(); track t.id) {
                <div class="replay-turn">
                  <div class="rt-meta">
                    <strong>{{ t.speakerName }}</strong> ({{ getLangName(t.detectedLanguage) }} → {{ getLangName(t.targetLanguage) }})
                    <button type="button" class="speak-pill" (click)="speech.speak(t.translatedText, t.targetLanguage)">🔊 Play</button>
                  </div>
                  <div class="rt-orig">{{ t.originalText }}</div>
                  <div class="rt-trans">{{ t.translatedText }}</div>
                </div>
              }
            </div>
          }
        </section>
      }
    </div>

    @if (activeCallSession() && selectedOrder(); as item) {
      <app-call-overlay
        [session]="activeCallSession()!"
        [order]="item.order"
        [customer]="item.customer"
        [partner]="item.partner"
        [viewerRole]="'PARTNER'"
        [languages]="languages()"
        (closed)="onCallClosed()"
      />
    }
  `,
  styles: [`
    .partner-layout {
      display: grid;
      grid-template-columns: minmax(340px, 470px) 1fr;
      gap: 22px;
      align-items: start;
    }
    .partner-layout.compact { grid-template-columns: 1fr; }

    .rider-shell { overflow: hidden; border-radius: 24px; box-shadow: var(--shadow-md); }
    .rider-banner {
      background: linear-gradient(135deg, #059669 0%, #10b981 100%);
      color: #fff;
      padding: 18px 20px;
    }
    .banner-top { display: flex; justify-content: space-between; align-items: flex-start; gap: 10px; margin-bottom: 12px; }
    .active-label { display: inline-flex; align-items: center; gap: 6px; font-size: 0.75rem; font-weight: 700; color: #d1fae5; }
    .rider-banner h2 { margin: 2px 0 0; font-size: 1.45rem; font-weight: 800; }
    .order-select {
      background: rgba(255, 255, 255, 0.18);
      color: #fff;
      border: 1px solid rgba(255, 255, 255, 0.32);
      border-radius: 10px;
      padding: 6px 8px;
      font-size: 0.78rem;
      font-weight: 700;
    }
    .order-select option { color: #0f172a; }
    .status-actions { display: grid; grid-template-columns: repeat(3, 1fr); gap: 6px; }
    .status-btn {
      border: 1px solid rgba(255, 255, 255, 0.3);
      background: rgba(255, 255, 255, 0.12);
      color: #fff;
      padding: 7px 6px;
      border-radius: 10px;
      font-size: 0.75rem;
      font-weight: 700;
      cursor: pointer;
    }
    .status-btn.active { background: #fff; color: #047857; }

    .rider-body { padding: 16px 18px 20px; display: flex; flex-direction: column; gap: 14px; }

    .bridge-grid { display: grid; grid-template-columns: 1fr; gap: 8px; }
    .lang-pill-card {
      padding: 10px 12px;
      border: 1px solid var(--border);
      border-radius: 14px;
      background: var(--bg-subtle);
    }
    .lang-pill-card label { display: block; font-size: 0.72rem; font-weight: 700; color: var(--text-secondary); margin-bottom: 6px; }
    .cust-lang-card {
      display: flex;
      justify-content: space-between;
      align-items: center;
      padding: 9px 12px;
      border-radius: 12px;
      background: var(--brand-soft);
      color: var(--brand-dark);
      font-size: 0.8rem;
    }

    .route-card {
      padding: 14px;
      border: 1px solid var(--border);
      border-radius: 16px;
      background: #fff;
    }
    .route-point { display: flex; align-items: flex-start; gap: 10px; }
    .pin { font-size: 0.9rem; line-height: 1.4; }
    .pin.pickup { color: var(--emerald); }
    .pin.drop { color: var(--danger); }
    .pt-label { font-size: 0.72rem; font-weight: 700; color: var(--text-muted); }
    .pt-val { font-size: 0.88rem; font-weight: 700; color: var(--text-primary); }
    .route-divider { height: 14px; border-left: 2px dashed var(--border-strong); margin: 4px 0 4px 5px; }
    .items-line {
      margin-top: 10px;
      padding-top: 10px;
      border-top: 1px solid var(--border);
      font-size: 0.78rem;
      color: var(--text-secondary);
      font-weight: 600;
    }

    .cod-banner {
      padding: 14px;
      border-radius: 16px;
      background: #fffbeb;
      border: 1.5px solid #fcd34d;
    }
    .cod-banner.paid { background: #ecfdf5; border-color: #6ee7b7; }
    .cod-banner.disputed { background: #fef2f2; border-color: #fca5a5; }
    .cod-top { display: flex; justify-content: space-between; align-items: flex-start; gap: 8px; margin-bottom: 10px; }
    .cod-title { font-size: 1rem; font-weight: 800; color: #92400e; }
    .cod-banner.paid .cod-title { color: #065f46; }
    .cod-banner.disputed .cod-title { color: #991b1b; }
    .cod-sub { font-size: 0.74rem; color: var(--text-secondary); margin-top: 2px; }
    .cod-actions { display: flex; flex-wrap: wrap; gap: 6px; }

    .va-head { display: flex; align-items: center; justify-content: space-between; gap: 8px; margin-bottom: 8px; font-size: 0.76rem; font-weight: 700; color: var(--text-secondary); }
    .va-list { display: flex; flex-direction: column; gap: 8px; }
    .va-btn {
      display: flex;
      align-items: center;
      gap: 10px;
      width: 100%;
      padding: 12px 14px;
      border-radius: 14px;
      border: 1.5px solid var(--border);
      background: #fff;
      color: var(--text-primary);
      font-size: 0.86rem;
      font-weight: 700;
      text-align: left;
      cursor: pointer;
      transition: all 0.14s;
    }
    .va-btn:hover { border-color: var(--brand); background: var(--brand-soft); }
    .va-icon { font-size: 1.05rem; }

    .call-btn { width: 100%; padding: 14px 16px; font-size: 0.96rem; border-radius: 14px; }

    .incoming-msgs { display: flex; flex-direction: column; gap: 8px; }
    .msg-row { padding: 10px 12px; border-radius: 12px; background: var(--bg-subtle); border: 1px solid var(--border); font-size: 0.8rem; }
    .msg-row.from-cust { background: var(--brand-soft); border-color: #c7d2fe; }
    .msg-meta { display: flex; align-items: center; gap: 6px; font-size: 0.7rem; color: var(--text-secondary); margin-bottom: 3px; }
    .msg-trans { font-weight: 800; color: var(--text-primary); }
    .msg-orig { font-size: 0.74rem; color: var(--text-muted); margin-top: 2px; }
    .speak-pill {
      margin-left: auto;
      border: none;
      background: #fff;
      border-radius: 999px;
      padding: 2px 8px;
      font-size: 0.7rem;
      font-weight: 700;
      cursor: pointer;
    }

    .history-shell { padding: 20px; border-radius: 22px; }
    .hist-header { display: flex; justify-content: space-between; align-items: flex-start; gap: 10px; margin-bottom: 16px; }
    .hist-header h3 { margin: 0; font-size: 1.12rem; font-weight: 800; }
    .hist-header p { margin: 3px 0 0; font-size: 0.8rem; color: var(--text-muted); }

    .hist-cards { display: flex; flex-direction: column; gap: 12px; }
    .call-card {
      border: 1.5px solid var(--border);
      border-radius: 16px;
      padding: 14px;
      background: #fff;
      transition: border-color 0.14s;
    }
    .call-card.expanded { border-color: var(--brand); }
    .cc-top { display: flex; justify-content: space-between; align-items: flex-start; gap: 10px; cursor: pointer; }
    .cc-title { font-weight: 800; font-size: 0.94rem; }
    .cc-langs { display: flex; align-items: center; gap: 8px; margin-top: 5px; }
    .cc-dur { font-size: 0.76rem; color: var(--text-muted); font-weight: 600; }

    .ai-summary-box {
      margin-top: 12px;
      padding: 12px 14px;
      border-radius: 12px;
      background: #f5f3ff;
      border: 1px solid #ddd6fe;
    }
    .ai-sum-title { font-size: 0.76rem; font-weight: 800; color: #5b21b6; margin-bottom: 6px; }
    .ai-sum-body {
      margin: 0;
      font-family: inherit;
      font-size: 0.8rem;
      line-height: 1.55;
      color: #334155;
      white-space: pre-wrap;
    }
    .cc-actions { margin-top: 10px; }

    .replay-box {
      margin-top: 16px;
      padding: 14px;
      border-radius: 16px;
      background: #f8fafc;
      border: 1px solid var(--border-strong);
      display: flex;
      flex-direction: column;
      gap: 10px;
    }
    .replay-head { display: flex; justify-content: space-between; align-items: center; }
    .replay-turn { padding: 10px; border-radius: 10px; background: #fff; border: 1px solid var(--border); font-size: 0.82rem; }
    .rt-meta { display: flex; align-items: center; gap: 6px; font-size: 0.72rem; color: var(--text-muted); margin-bottom: 4px; }
    .rt-orig { color: var(--text-secondary); }
    .rt-trans { font-weight: 700; color: var(--text-primary); margin-top: 2px; }

    @media (max-width: 960px) {
      .partner-layout { grid-template-columns: 1fr; }
    }
  `]
})
export class PartnerComponent implements OnInit, OnDestroy {
  private api = inject(ApiService);
  private realtime = inject(RealtimeService);
  readonly speech = inject(SpeechService);

  @Input() compactMode = false;

  readonly languages = signal<SupportedLanguage[]>(FALLBACK_LANGUAGES);
  readonly orders = signal<EnrichedOrder[]>([]);
  readonly selectedOrder = signal<EnrichedOrder | null>(null);
  readonly partnerLanguage = signal('hi-IN');
  readonly quickPhrases = signal<QuickPhrase[]>([]);
  readonly quickMessages = signal<QuickMessage[]>([]);
  readonly callHistory = signal<EnrichedCall[]>([]);
  readonly activeCallSession = signal<CallSession | null>(null);
  readonly startingCall = signal(false);
  readonly expandedCallId = signal<number | null>(null);
  readonly replayedTranscripts = signal<CallTranscript[]>([]);
  readonly replayedSessionCode = signal('');
  readonly retranslatingMessages = signal(false);

  private unsubs: Array<() => void> = [];

  ngOnInit(): void {
    this.api.getLanguages().subscribe({ next: langs => this.languages.set(langs), error: () => {} });
    this.loadOrders();
    this.loadCallHistory();
    this.loadQuickPhrases();
    this.unsubs.push(this.realtime.subscribe('/topic/orders', () => this.loadOrders()));
    this.unsubs.push(this.realtime.subscribe('/topic/users/language', (updatedUser: any) => {
      if (!updatedUser?.id) return;
      this.orders.update(list => list.map(o => ({
        ...o,
        customer: o.customer?.id === updatedUser.id ? updatedUser : o.customer,
        partner: o.partner?.id === updatedUser.id ? updatedUser : o.partner
      })));
      this.selectedOrder.update(curr => {
        if (!curr) return null;
        return {
          ...curr,
          customer: curr.customer?.id === updatedUser.id ? updatedUser : curr.customer,
          partner: curr.partner?.id === updatedUser.id ? updatedUser : curr.partner
        };
      });
    }));
  }

  ngOnDestroy(): void {
    this.unsubs.forEach(u => u());
  }

  loadOrders(): void {
    this.api.getOrders().subscribe({
      next: (list) => {
        this.orders.set(list);
        const curr = this.selectedOrder();
        const match = curr ? list.find(x => x.order.id === curr.order.id) : list[0];
        if (match) this.setSelectedOrder(match);
      },
      error: () => {}
    });
  }

  selectOrderById(orderId: number): void {
    const found = this.orders().find(o => o.order.id === Number(orderId));
    if (found) this.setSelectedOrder(found);
  }

  private setSelectedOrder(item: EnrichedOrder): void {
    const prevId = this.selectedOrder()?.order.id;
    this.selectedOrder.set(item);
    if (item.partner?.preferredLanguage && prevId !== item.order.id) {
      this.partnerLanguage.set(item.partner.preferredLanguage);
      this.loadQuickPhrases();
    }
    if (prevId !== item.order.id) {
      this.subscribeToOrderTopics(item.order.id);
      this.api.getQuickMessages(item.order.id).subscribe({
        next: msgs => {
          this.quickMessages.set(msgs);
          this.retranslateQuickMessages(this.partnerLanguage());
        },
        error: () => {}
      });
    }
  }

  private subscribeToOrderTopics(orderId: number): void {
    this.unsubs.push(this.realtime.subscribe(`/topic/orders/${orderId}`, (updatedOrder: any) => {
      this.orders.update(list => list.map(o => o.order.id === updatedOrder.id ? { ...o, order: updatedOrder } : o));
      if (this.selectedOrder()?.order.id === updatedOrder.id) {
        this.selectedOrder.update(curr => curr ? { ...curr, order: updatedOrder } : null);
      }
    }));

    this.unsubs.push(this.realtime.subscribe(`/topic/orders/${orderId}/quick-messages`, (qm: QuickMessage) => {
      this.quickMessages.update(list => list.some(m => m.id === qm.id) ? list : [qm, ...list]);
      if (qm.targetLanguage !== this.partnerLanguage()) {
        this.retranslateQuickMessages(this.partnerLanguage());
      } else if (qm.senderRole === 'CUSTOMER') {
        this.speech.speak(qm.translatedText, this.partnerLanguage());
      }
    }));

    this.unsubs.push(this.realtime.subscribe(`/topic/orders/${orderId}/call-events`, (evt: any) => {
      if (evt?.type === 'CALL_STARTED' && evt.session && !this.activeCallSession()) {
        this.activeCallSession.set(evt.session);
      }
    }));
  }

  onPartnerLangChange(langCode: string): void {
    this.partnerLanguage.set(langCode);
    this.loadQuickPhrases();
    this.retranslateQuickMessages(langCode);
    const partner = this.selectedOrder()?.partner;
    if (partner) {
      this.api.updateUserLanguage(partner.id, langCode, true).subscribe();
    }
  }

  private retranslateQuickMessages(targetLang: string): void {
    const msgs = this.quickMessages();
    if (!msgs.length) return;
    this.retranslatingMessages.set(true);
    const payload = msgs.map(m => ({
      id: m.id,
      text: m.originalText,
      sourceLanguage: m.sourceLanguage
    }));
    this.api.translateBatch(targetLang, payload).subscribe({
      next: (translatedList) => {
        const byId = new Map(translatedList.map(r => [r.id, r]));
        this.quickMessages.update(list =>
          list.map(m => {
            const hit = byId.get(m.id);
            return hit ? { ...m, targetLanguage: hit.targetLanguage, translatedText: hit.translatedText } : m;
          })
        );
        this.retranslatingMessages.set(false);
      },
      error: () => this.retranslatingMessages.set(false)
    });
  }

  loadQuickPhrases(): void {
    this.api.getQuickPhrases('PARTNER', this.partnerLanguage()).subscribe({
      next: list => this.quickPhrases.set(list),
      error: () => {}
    });
  }

  setOrderStatus(status: string): void {
    const item = this.selectedOrder();
    if (!item) return;
    this.api.updateOrderStatus(item.order.id, status).subscribe({
      next: (updated) => {
        this.selectedOrder.update(c => c ? { ...c, order: updated } : null);
      }
    });
  }

  sendVoiceAlert(text: string): void {
    const item = this.selectedOrder();
    if (!item) return;
    this.api.sendQuickMessage(item.order.id, {
      senderRole: 'PARTNER',
      senderName: item.partner?.name || 'Ravi Kumar',
      sourceLanguage: this.partnerLanguage(),
      targetLanguage: item.customer?.preferredLanguage || 'ta-IN',
      text,
      autoDetect: true
    }).subscribe({
      next: (qm) => {
        this.quickMessages.update(list => list.some(m => m.id === qm.id) ? list : [qm, ...list]);
        this.speech.speak(qm.translatedText, qm.targetLanguage);
      }
    });
  }

  sendUpiLink(): void {
    const item = this.selectedOrder();
    if (!item) return;
    this.api.sendCodUpi(item.order.id).subscribe(() => this.loadOrders());
  }

  logPtp(): void {
    const item = this.selectedOrder();
    if (!item) return;
    this.api.logCodPtp(item.order.id, 'Today at Doorstep Handover').subscribe(() => this.loadOrders());
  }

  markCodPaid(): void {
    const item = this.selectedOrder();
    if (!item) return;
    this.api.markCodPaid(item.order.id, 'UPI').subscribe(() => this.loadOrders());
  }

  reportDispute(): void {
    const item = this.selectedOrder();
    if (!item) return;
    this.api.flagCodDispute(item.order.id, 'Customer questioned COD bill amount').subscribe(() => this.loadOrders());
  }

  startCall(): void {
    const item = this.selectedOrder();
    if (!item || this.startingCall()) return;
    this.startingCall.set(true);
    this.api.startCall({
      orderId: item.order.id,
      customerLanguage: item.customer?.preferredLanguage || 'ta-IN',
      partnerLanguage: this.partnerLanguage(),
      autoDetectEnabled: true
    }).subscribe({
      next: (session) => {
        this.activeCallSession.set(session);
        this.startingCall.set(false);
      },
      error: () => this.startingCall.set(false)
    });
  }

  onCallClosed(): void {
    this.activeCallSession.set(null);
    this.loadCallHistory();
    this.loadOrders();
  }

  loadCallHistory(): void {
    this.api.getCalls().subscribe({
      next: calls => this.callHistory.set(calls),
      error: () => {}
    });
  }

  toggleExpand(id: number): void {
    this.expandedCallId.set(this.expandedCallId() === id ? null : id);
  }

  loadTranscriptReplay(sessionCode: string): void {
    this.replayedSessionCode.set(sessionCode);
    this.api.getCallTranscripts(sessionCode).subscribe({
      next: list => this.replayedTranscripts.set(list),
      error: () => {}
    });
  }

  formatDur(seconds?: number): string {
    if (!seconds) return 'Live';
    const m = Math.floor(seconds / 60);
    const s = seconds % 60;
    return `${m}m ${s}s`;
  }

  getLangName(code: string): string {
    return this.languages().find(l => l.code === code)?.name || code;
  }

  getLangLabel(code: string): string {
    const l = this.languages().find(x => x.code === code);
    return l ? `${l.name} (${l.nativeName})` : code;
  }
}
