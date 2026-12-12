import { Component, Input, OnDestroy, OnInit, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ApiService } from '../../core/api.service';
import { RealtimeService } from '../../core/realtime.service';
import { SpeechService } from '../../core/speech.service';
import {
  CallSession,
  EnrichedCall,
  EnrichedOrder,
  FALLBACK_LANGUAGES,
  InboundTicket,
  QuickMessage,
  QuickPhrase,
  SupportedLanguage
} from '../../core/models';
import { CallOverlayComponent } from '../call-overlay/call-overlay.component';

@Component({
  selector: 'app-customer',
  standalone: true,
  imports: [CommonModule, FormsModule, CallOverlayComponent],
  template: `
    <div class="customer-layout" [class.compact]="compactMode">
      <!-- Left Column: Live Order Tracking & Multilingual Call (Matches Approved Mockup 1) -->
      <section class="tracker-shell card">
        @if (selectedOrder(); as item) {
          <!-- Deep Indigo Hero Header -->
          <div class="hero-header">
            <div class="hero-top">
              <span class="brand-chip">⚡ QuickVaani Express</span>
              <select class="order-switcher" [ngModel]="item.order.id" (ngModelChange)="selectOrderById($event)">
                @for (o of orders(); track o.order.id) {
                  <option [ngValue]="o.order.id">#{{ o.order.orderCode }} • {{ o.order.status.replace('_', ' ') }}</option>
                }
              </select>
            </div>
            <h1 class="eta-title">
              @if (item.order.status === 'DELIVERED') {
                Order Delivered!
              } @else {
                Arriving in {{ item.order.etaMinutes }} mins
              }
            </h1>
            <p class="eta-sub">
              {{ item.order.status === 'DELIVERED' ? 'Handed over safely' : 'Delivery partner is nearby • OTP: ' + item.order.deliveryOtp }}
            </p>
          </div>

          <div class="tracker-body">
            <!-- Interactive SVG Route Map Card -->
            <div class="map-card">
              <svg viewBox="0 0 420 150" class="route-svg" aria-label="Delivery route map">
                <rect width="420" height="150" fill="#eef2f6" rx="14" />
                <path d="M0 40 L420 40 M0 105 L420 105 M90 0 L90 150 M210 0 L210 150 M330 0 L330 150" stroke="#ffffff" stroke-width="10" />
                <path d="M55 112 Q125 32 205 72 T340 48" fill="none" stroke="#10b981" stroke-width="4" stroke-dasharray="7 6" stroke-linecap="round" />
                <!-- Scooter Position -->
                <circle cx="118" cy="70" r="15" fill="#4f46e5" opacity="0.18" />
                <circle cx="118" cy="70" r="9" fill="#4f46e5" />
                <text x="118" y="74" text-anchor="middle" fill="#fff" font-size="10" font-weight="700">🛵</text>
                <!-- Drop Pin -->
                <circle cx="340" cy="48" r="11" fill="#10b981" />
                <circle cx="340" cy="48" r="4" fill="#ffffff" />
              </svg>
              <div class="map-eta-pill">Arriving • {{ item.order.distanceKm }} km</div>
              @if (item.order.paymentMode === 'COD') {
                <div class="map-cod-pill">COD ₹{{ item.order.codAmount }} • {{ item.order.codStatus }}</div>
              }
            </div>

            <!-- 3-Step Delivery Progress Bar -->
            <div class="stepper">
              <div class="step" [class.done]="stepIndex(item.order.status) >= 0">
                <span class="dot">✓</span>
                <span>Packed</span>
              </div>
              <div class="step-line" [class.done]="stepIndex(item.order.status) >= 1"></div>
              <div class="step" [class.done]="stepIndex(item.order.status) >= 1" [class.current]="stepIndex(item.order.status) === 1">
                <span class="dot">●</span>
                <span>On the Way</span>
              </div>
              <div class="step-line" [class.done]="stepIndex(item.order.status) >= 2"></div>
              <div class="step" [class.done]="stepIndex(item.order.status) >= 2">
                <span class="dot">{{ item.order.status === 'DELIVERED' ? '✓' : '◎' }}</span>
                <span>{{ item.order.status === 'DELIVERED' ? 'Delivered' : 'Arriving' }}</span>
              </div>
            </div>

            <!-- Partner Profile Card -->
            <div class="partner-card">
              <div class="avatar">{{ item.partner?.avatarInitials || 'RK' }}</div>
              <div class="p-meta">
                <div class="p-label">Delivery Partner</div>
                <div class="p-name">{{ item.partner?.name || 'Ravi Kumar' }}</div>
                <div class="p-badges">
                  <span class="star">★ {{ item.partner?.rating || 4.9 }}</span>
                  <span class="pill pill-brand">Speaks {{ getLangLabel(item.partner?.preferredLanguage || 'hi-IN') }}</span>
                </div>
              </div>
              <div class="otp-box">
                <span>OTP</span>
                <strong>{{ item.order.deliveryOtp }}</strong>
              </div>
            </div>

            <!-- 8-Language Selector + Auto-Detect -->
            <div class="lang-box">
              <div class="lang-box-head">
                <label>My Preferred Language (8 Indian Languages)</label>
                <button type="button" class="auto-pill" [class.active]="autoDetect()" (click)="toggleAutoDetect()">
                  Auto-Detect {{ autoDetect() ? 'ON' : 'OFF' }}
                </button>
              </div>
              <select class="select" [ngModel]="customerLanguage()" (ngModelChange)="onCustomerLangChange($event)">
                @for (lang of languages(); track lang.code) {
                  <option [value]="lang.code">{{ lang.name }} ({{ lang.nativeName }}) — {{ lang.region }}</option>
                }
              </select>
            </div>

            <!-- One-Tap Translated Quick Delivery Messages -->
            <div class="quick-section">
              <div class="section-label">Quick Delivery Messages (Auto-Translated to Partner)</div>
              <div class="chip-grid">
                @for (qp of quickPhrases(); track qp.id) {
                  <button type="button" class="quick-chip" (click)="sendQuickMsg(qp.localized)">
                    {{ qp.localized }}
                  </button>
                }
              </div>
            </div>

            <!-- Primary Green Call CTA -->
            <button type="button" class="btn btn-emerald call-cta" (click)="startVoiceCall()" [disabled]="startingCall()">
              <span>📞</span>
              <span>{{ startingCall() ? 'Connecting AI Voice Bridge...' : 'Call Partner with Live AI Translation' }}</span>
            </button>

            <!-- Live Translated Quick Messages Thread -->
            @if (quickMessages().length > 0) {
              <div class="qm-feed">
                <div class="section-label">
                  Live Translated Order Messages ({{ getLangName(customerLanguage()) }})
                  @if (retranslatingMessages()) {
                    <span class="pill pill-brand" style="margin-left:6px">Updating...</span>
                  }
                </div>
                @for (qm of quickMessages().slice(0, 6); track qm.id) {
                  <div class="qm-item" [class.from-partner]="qm.senderRole === 'PARTNER'">
                    <div class="qm-top">
                      <strong>{{ qm.senderName }}</strong>
                      <span>{{ getLangName(qm.sourceLanguage) }} → {{ getLangName(qm.targetLanguage) }}</span>
                      <button type="button" class="mini-speak" (click)="speech.speak(qm.translatedText, qm.targetLanguage)">🔊</button>
                    </div>
                    <div class="qm-orig">{{ qm.originalText }}</div>
                    <div class="qm-trans">{{ qm.translatedText }}</div>
                  </div>
                }
              </div>
            }
          </div>
        }
      </section>

      <!-- Right Column: Quick Store Checkout + Multilingual Inbound AI Support (Test Case 3) + Call History -->
      @if (!compactMode) {
        <section class="side-column">
          <!-- Instant Quick-Commerce Order Builder -->
          <div class="card panel">
            <div class="panel-head">
              <div>
                <h3>Place Quick-Commerce Order</h3>
                <p>10-minute delivery • Supports COD & Prepaid</p>
              </div>
              <span class="pill pill-emerald">8 Languages</span>
            </div>

            <div class="product-grid">
              @for (p of catalog; track p.name) {
                <button type="button" class="product-tile" [class.selected]="isInCart(p.name)" (click)="toggleProduct(p)">
                  <span class="p-emoji">{{ p.emoji }}</span>
                  <span class="p-title">{{ p.name }}</span>
                  <span class="p-price">₹{{ p.price }}</span>
                </button>
              }
            </div>

            <div class="checkout-row">
              <div class="pay-toggle">
                <button type="button" [class.active]="newOrderPayment === 'COD'" (click)="newOrderPayment = 'COD'">Cash on Delivery (COD)</button>
                <button type="button" [class.active]="newOrderPayment === 'PREPAID'" (click)="newOrderPayment = 'PREPAID'">Prepaid UPI</button>
              </div>
              <button type="button" class="btn btn-primary" (click)="placeOrder()" [disabled]="cartTotal() === 0 || placingOrder()">
                {{ placingOrder() ? 'Placing...' : 'Place Order • ₹' + cartTotal() }}
              </button>
            </div>
          </div>

          <!-- Reference Test Case 3: Multilingual Inbound AI Support Agent -->
          <div class="card panel">
            <div class="panel-head">
              <div>
                <h3>24/7 Inbound AI Support Agent</h3>
                <p>Ask in Tamil, Hindi, Telugu, Kannada, Malayalam, Bengali, Marathi or Hinglish</p>
              </div>
              <span class="pill pill-brand">ConvoZen Inbound</span>
            </div>

            <div class="sample-queries">
              <button type="button" class="sample-btn" (click)="askInboundSample('te-IN', 'నా ఆర్డర్ స్టేటస్ ఏమిటి?')">Telugu: Track Order</button>
              <button type="button" class="sample-btn" (click)="askInboundSample('bn-IN', 'বাক্সের মধ্যে একটি আইটেম মিসিং আছে, রিফান্ড চাই।')">Bengali: Missing Refund</button>
              <button type="button" class="sample-btn" (click)="askInboundSample('mr-IN', 'कृपया डिलिव्हरी पिन टॉवर B गेटवर बदला.')">Marathi: Pin Update</button>
              <button type="button" class="sample-btn" (click)="askInboundSample('hi-IN', 'Mera order kahan hai bhaiya?')">Hinglish: Order ETA</button>
            </div>

            <form class="inbound-form" (ngSubmit)="submitInbound()">
              <input class="input" [(ngModel)]="inboundQuery" name="inboundQuery" placeholder="Type or speak your delivery question in any Indian language..." />
              <button type="submit" class="btn btn-primary btn-sm" [disabled]="askingInbound() || !inboundQuery.trim()">
                {{ askingInbound() ? '...' : 'Ask AI' }}
              </button>
            </form>

            @if (lastInboundReply(); as reply) {
              <div class="inbound-reply">
                <div class="reply-head">
                  <span class="pill pill-emerald">{{ reply.detectedIntent }}</span>
                  <span class="pill pill-slate">{{ getLangName(reply.detectedLanguage) }}</span>
                  <span class="pill" [class.pill-emerald]="reply.resolutionStatus === 'AI_RESOLVED'" [class.pill-brand]="reply.resolutionStatus === 'SMART_ROUTED'" [class.pill-danger]="reply.resolutionStatus === 'ESCALATED'">
                    {{ reply.resolutionStatus.replace('_', ' ') }}
                  </span>
                  <button type="button" class="mini-speak" (click)="speech.speak(reply.aiResponseLocalized, reply.detectedLanguage)">🔊 Hear Reply</button>
                </div>
                <p class="reply-local">{{ reply.aiResponseLocalized }}</p>
                @if (reply.detectedLanguage !== 'en-IN') {
                  <p class="reply-en">EN: {{ reply.aiResponseEnglish }}</p>
                }
                <div class="reply-foot">Ticket #{{ reply.ticketCode }} • Routed to {{ reply.routedTeam }}</div>
              </div>
            }
          </div>

          <!-- Customer Call History & AI Summaries -->
          <div class="card panel">
            <div class="panel-head">
              <div>
                <h3>Recent Multilingual Calls & AI Summaries</h3>
                <p>Full translated history saved to MySQL</p>
              </div>
            </div>
            <div class="history-list">
              @for (c of callHistory().slice(0, 3); track c.session.id) {
                <div class="history-item">
                  <div class="h-top">
                    <strong>#{{ c.order?.orderCode }} • {{ c.partner?.name || 'Ravi Kumar' }}</strong>
                    <span class="pill pill-brand">{{ getLangName(c.session.customerLanguage) }} ⇄ {{ getLangName(c.session.partnerLanguage) }}</span>
                    <span class="pill" [class.pill-emerald]="c.session.outcomeTag !== 'Escalated'" [class.pill-danger]="c.session.outcomeTag === 'Escalated'">
                      {{ c.session.outcomeTag || c.session.status }}
                    </span>
                  </div>
                  @if (c.session.aiSummary) {
                    <pre class="h-summary">{{ c.session.aiSummary }}</pre>
                  }
                </div>
              }
            </div>
          </div>
        </section>
      }
    </div>

    <!-- Live Multilingual Voice Call Overlay -->
    @if (activeCallSession() && selectedOrder(); as item) {
      <app-call-overlay
        [session]="activeCallSession()!"
        [order]="item.order"
        [customer]="item.customer"
        [partner]="item.partner"
        [viewerRole]="'CUSTOMER'"
        [languages]="languages()"
        (closed)="onCallClosed()"
      />
    }
  `,
  styles: [`
    .customer-layout {
      display: grid;
      grid-template-columns: minmax(340px, 460px) 1fr;
      gap: 22px;
      align-items: start;
    }
    .customer-layout.compact {
      grid-template-columns: 1fr;
    }
    .tracker-shell {
      overflow: hidden;
      border-radius: 24px;
      box-shadow: var(--shadow-md);
    }
    .hero-header {
      background: linear-gradient(135deg, #4338ca 0%, #4f46e5 60%, #6366f1 100%);
      color: #fff;
      padding: 18px 20px 20px;
    }
    .hero-top {
      display: flex;
      align-items: center;
      justify-content: space-between;
      gap: 8px;
      margin-bottom: 10px;
    }
    .brand-chip {
      background: rgba(255, 255, 255, 0.92);
      color: #3730a3;
      padding: 4px 10px;
      border-radius: 999px;
      font-size: 0.74rem;
      font-weight: 800;
    }
    .order-switcher {
      background: rgba(255, 255, 255, 0.16);
      color: #fff;
      border: 1px solid rgba(255, 255, 255, 0.28);
      border-radius: 9px;
      padding: 4px 8px;
      font-size: 0.76rem;
      font-weight: 600;
    }
    .order-switcher option { color: #0f172a; }
    .eta-title { margin: 0; font-size: 1.55rem; font-weight: 800; letter-spacing: -0.02em; }
    .eta-sub { margin: 4px 0 0; font-size: 0.85rem; color: #e0e7ff; }

    .tracker-body {
      padding: 16px 18px 20px;
      display: flex;
      flex-direction: column;
      gap: 14px;
    }
    .map-card {
      position: relative;
      border-radius: 16px;
      overflow: hidden;
      border: 1px solid var(--border);
    }
    .route-svg { display: block; width: 100%; height: auto; }
    .map-eta-pill {
      position: absolute;
      top: 10px;
      right: 10px;
      background: #10b981;
      color: #fff;
      padding: 4px 10px;
      border-radius: 999px;
      font-size: 0.74rem;
      font-weight: 700;
      box-shadow: 0 4px 10px rgba(16, 185, 129, 0.35);
    }
    .map-cod-pill {
      position: absolute;
      bottom: 10px;
      left: 10px;
      background: #fffbeb;
      color: #b45309;
      border: 1px solid #fcd34d;
      padding: 4px 10px;
      border-radius: 999px;
      font-size: 0.72rem;
      font-weight: 700;
    }

    .stepper {
      display: flex;
      align-items: center;
      justify-content: space-between;
      padding: 4px 6px;
    }
    .step {
      display: flex;
      flex-direction: column;
      align-items: center;
      gap: 4px;
      font-size: 0.72rem;
      font-weight: 700;
      color: var(--text-muted);
    }
    .step .dot {
      width: 24px;
      height: 24px;
      border-radius: 50%;
      background: #e2e8f0;
      color: #64748b;
      display: flex;
      align-items: center;
      justify-content: center;
      font-size: 0.72rem;
    }
    .step.done { color: var(--brand-dark); }
    .step.done .dot { background: var(--brand); color: #fff; }
    .step.current .dot { box-shadow: 0 0 0 5px rgba(79, 70, 229, 0.2); }
    .step-line { flex: 1; height: 3px; background: #e2e8f0; margin: 0 6px 18px; border-radius: 4px; }
    .step-line.done { background: var(--brand); }

    .partner-card {
      display: flex;
      align-items: center;
      gap: 12px;
      padding: 12px;
      border: 1px solid var(--border);
      border-radius: 16px;
      background: var(--bg-subtle);
    }
    .avatar {
      width: 48px;
      height: 48px;
      border-radius: 50%;
      background: linear-gradient(135deg, #4f46e5, #10b981);
      color: #fff;
      font-weight: 800;
      display: flex;
      align-items: center;
      justify-content: center;
      flex-shrink: 0;
    }
    .p-meta { flex: 1; }
    .p-label { font-size: 0.7rem; color: var(--text-muted); font-weight: 600; }
    .p-name { font-weight: 800; font-size: 0.98rem; }
    .p-badges { display: flex; align-items: center; gap: 6px; margin-top: 3px; flex-wrap: wrap; }
    .star { font-size: 0.78rem; font-weight: 700; color: #d97706; }
    .otp-box {
      text-align: center;
      background: #eef2ff;
      border: 1px dashed #818cf8;
      border-radius: 10px;
      padding: 6px 10px;
    }
    .otp-box span { display: block; font-size: 0.65rem; font-weight: 700; color: #4338ca; }
    .otp-box strong { font-size: 0.95rem; letter-spacing: 0.08em; color: #1e1b4b; }

    .lang-box {
      padding: 12px;
      border: 1px solid var(--border);
      border-radius: 14px;
      background: #fff;
    }
    .lang-box-head {
      display: flex;
      align-items: center;
      justify-content: space-between;
      margin-bottom: 8px;
      gap: 8px;
    }
    .lang-box-head label { font-size: 0.75rem; font-weight: 700; color: var(--text-secondary); }
    .auto-pill {
      border: 1px solid var(--border-strong);
      background: #f1f5f9;
      color: #475569;
      border-radius: 999px;
      padding: 3px 9px;
      font-size: 0.7rem;
      font-weight: 700;
      cursor: pointer;
    }
    .auto-pill.active {
      background: var(--emerald-soft);
      color: var(--emerald-dark);
      border-color: #6ee7b7;
    }

    .section-label { font-size: 0.74rem; font-weight: 700; color: var(--text-secondary); margin-bottom: 7px; }
    .chip-grid { display: flex; flex-wrap: wrap; gap: 6px; }
    .quick-chip {
      border: 1px solid var(--border-strong);
      background: #fff;
      color: var(--text-primary);
      border-radius: 999px;
      padding: 7px 12px;
      font-size: 0.78rem;
      font-weight: 600;
      cursor: pointer;
      transition: all 0.14s;
      text-align: left;
    }
    .quick-chip:hover {
      border-color: var(--brand);
      background: var(--brand-soft);
      color: var(--brand-dark);
    }

    .call-cta { width: 100%; padding: 14px 16px; font-size: 0.95rem; border-radius: 14px; }

    .qm-feed { display: flex; flex-direction: column; gap: 8px; }
    .qm-item {
      padding: 10px 12px;
      border-radius: 12px;
      background: var(--brand-soft);
      border: 1px solid #c7d2fe;
      font-size: 0.8rem;
    }
    .qm-item.from-partner { background: var(--emerald-soft); border-color: #a7f3d0; }
    .qm-top { display: flex; align-items: center; gap: 6px; font-size: 0.7rem; color: var(--text-secondary); margin-bottom: 3px; }
    .qm-orig { color: var(--text-secondary); }
    .qm-trans { font-weight: 700; color: var(--text-primary); margin-top: 2px; }
    .mini-speak {
      margin-left: auto;
      border: none;
      background: rgba(255, 255, 255, 0.85);
      border-radius: 999px;
      padding: 2px 8px;
      cursor: pointer;
      font-size: 0.72rem;
      font-weight: 700;
    }

    .side-column { display: flex; flex-direction: column; gap: 18px; }
    .panel { padding: 18px 20px; }
    .panel-head { display: flex; align-items: flex-start; justify-content: space-between; gap: 10px; margin-bottom: 14px; }
    .panel-head h3 { margin: 0; font-size: 1.02rem; font-weight: 800; }
    .panel-head p { margin: 3px 0 0; font-size: 0.8rem; color: var(--text-muted); }

    .product-grid {
      display: grid;
      grid-template-columns: repeat(auto-fill, minmax(128px, 1fr));
      gap: 10px;
      margin-bottom: 14px;
    }
    .product-tile {
      display: flex;
      flex-direction: column;
      align-items: flex-start;
      gap: 4px;
      padding: 10px;
      border-radius: 14px;
      border: 1.5px solid var(--border);
      background: var(--bg-subtle);
      cursor: pointer;
      transition: all 0.14s;
    }
    .product-tile.selected {
      border-color: var(--brand);
      background: var(--brand-soft);
    }
    .p-emoji { font-size: 1.4rem; }
    .p-title { font-size: 0.8rem; font-weight: 700; color: var(--text-primary); text-align: left; }
    .p-price { font-size: 0.78rem; font-weight: 800; color: var(--emerald-dark); }

    .checkout-row { display: flex; align-items: center; justify-content: space-between; gap: 10px; flex-wrap: wrap; }
    .pay-toggle { display: flex; background: #f1f5f9; padding: 3px; border-radius: 10px; gap: 3px; }
    .pay-toggle button {
      border: none;
      background: transparent;
      padding: 7px 10px;
      border-radius: 8px;
      font-size: 0.76rem;
      font-weight: 700;
      color: var(--text-secondary);
      cursor: pointer;
    }
    .pay-toggle button.active { background: #fff; color: var(--brand-dark); box-shadow: var(--shadow-sm); }

    .sample-queries { display: flex; flex-wrap: wrap; gap: 6px; margin-bottom: 10px; }
    .sample-btn {
      border: 1px solid #c7d2fe;
      background: #eef2ff;
      color: #3730a3;
      border-radius: 999px;
      padding: 5px 10px;
      font-size: 0.73rem;
      font-weight: 700;
      cursor: pointer;
    }
    .inbound-form { display: flex; gap: 8px; }
    .inbound-reply {
      margin-top: 12px;
      padding: 12px 14px;
      border-radius: 14px;
      background: #f8fafc;
      border: 1px solid var(--border);
    }
    .reply-head { display: flex; align-items: center; gap: 6px; flex-wrap: wrap; margin-bottom: 8px; }
    .reply-local { margin: 0 0 4px; font-size: 0.9rem; font-weight: 700; color: var(--text-primary); }
    .reply-en { margin: 0 0 6px; font-size: 0.78rem; color: var(--text-secondary); }
    .reply-foot { font-size: 0.72rem; color: var(--text-muted); font-weight: 600; }

    .history-list { display: flex; flex-direction: column; gap: 10px; }
    .history-item {
      padding: 12px;
      border-radius: 14px;
      border: 1px solid var(--border);
      background: var(--bg-subtle);
    }
    .h-top { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; margin-bottom: 6px; font-size: 0.84rem; }
    .h-summary {
      margin: 0;
      font-family: inherit;
      font-size: 0.78rem;
      line-height: 1.5;
      color: var(--text-secondary);
      white-space: pre-wrap;
    }

    @media (max-width: 960px) {
      .customer-layout { grid-template-columns: 1fr; }
    }
  `]
})
export class CustomerComponent implements OnInit, OnDestroy {
  private api = inject(ApiService);
  private realtime = inject(RealtimeService);
  readonly speech = inject(SpeechService);

  @Input() compactMode = false;

  readonly languages = signal<SupportedLanguage[]>(FALLBACK_LANGUAGES);
  readonly orders = signal<EnrichedOrder[]>([]);
  readonly selectedOrder = signal<EnrichedOrder | null>(null);
  readonly customerLanguage = signal('ta-IN');
  readonly autoDetect = signal(true);
  readonly quickPhrases = signal<QuickPhrase[]>([]);
  readonly quickMessages = signal<QuickMessage[]>([]);
  readonly callHistory = signal<EnrichedCall[]>([]);
  readonly activeCallSession = signal<CallSession | null>(null);
  readonly startingCall = signal(false);
  readonly placingOrder = signal(false);
  readonly askingInbound = signal(false);
  readonly lastInboundReply = signal<InboundTicket | null>(null);
  readonly retranslatingMessages = signal(false);

  inboundQuery = '';
  newOrderPayment: 'COD' | 'PREPAID' = 'COD';

  readonly catalog = [
    { name: 'A2 Cow Milk (1L)', price: 95, emoji: '🥛' },
    { name: 'Tender Coconut (2)', price: 110, emoji: '🥥' },
    { name: 'Fresh Paneer (200g)', price: 90, emoji: '🧀' },
    { name: 'Alphonso Mangoes', price: 240, emoji: '🥭' },
    { name: 'Sourdough Bread', price: 120, emoji: '🍞' },
    { name: 'Filter Coffee', price: 155, emoji: '☕' }
  ];
  selectedProducts = new Set<string>(['A2 Cow Milk (1L)', 'Tender Coconut (2)', 'Fresh Paneer (200g)']);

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
        const current = this.selectedOrder();
        const match = current ? list.find(x => x.order.id === current.order.id) : list[0];
        if (match) {
          this.setSelectedOrder(match);
        }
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
    if (item.customer?.preferredLanguage && prevId !== item.order.id) {
      this.customerLanguage.set(item.customer.preferredLanguage);
      this.autoDetect.set(item.customer.autoDetectEnabled ?? true);
      this.loadQuickPhrases();
    }
    if (prevId !== item.order.id) {
      this.subscribeToOrderTopics(item.order.id);
      this.api.getQuickMessages(item.order.id).subscribe({
        next: msgs => {
          this.quickMessages.set(msgs);
          this.retranslateQuickMessages(this.customerLanguage());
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
      if (qm.targetLanguage !== this.customerLanguage()) {
        this.retranslateQuickMessages(this.customerLanguage());
      } else if (qm.senderRole === 'PARTNER') {
        this.speech.speak(qm.translatedText, this.customerLanguage());
      }
    }));

    this.unsubs.push(this.realtime.subscribe(`/topic/orders/${orderId}/call-events`, (evt: any) => {
      if (evt?.type === 'CALL_STARTED' && evt.session && !this.activeCallSession()) {
        this.activeCallSession.set(evt.session);
      }
    }));
  }

  stepIndex(status: string): number {
    switch (status) {
      case 'PLACED':
      case 'PACKED': return 0;
      case 'OUT_FOR_DELIVERY': return 1;
      case 'ARRIVING':
      case 'DELIVERED': return 2;
      default: return 1;
    }
  }

  onCustomerLangChange(langCode: string): void {
    this.customerLanguage.set(langCode);
    this.loadQuickPhrases();
    this.retranslateQuickMessages(langCode);
    const cust = this.selectedOrder()?.customer;
    if (cust) {
      this.api.updateUserLanguage(cust.id, langCode, this.autoDetect()).subscribe();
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

  toggleAutoDetect(): void {
    this.autoDetect.update(v => !v);
    const cust = this.selectedOrder()?.customer;
    if (cust) {
      this.api.updateUserLanguage(cust.id, this.customerLanguage(), this.autoDetect()).subscribe();
    }
  }

  loadQuickPhrases(): void {
    this.api.getQuickPhrases('CUSTOMER', this.customerLanguage()).subscribe({
      next: phrases => this.quickPhrases.set(phrases),
      error: () => {}
    });
  }

  sendQuickMsg(text: string): void {
    const item = this.selectedOrder();
    if (!item) return;
    this.api.sendQuickMessage(item.order.id, {
      senderRole: 'CUSTOMER',
      senderName: item.customer?.name || 'Priya Sundaram',
      sourceLanguage: this.customerLanguage(),
      targetLanguage: item.partner?.preferredLanguage || 'hi-IN',
      text,
      autoDetect: this.autoDetect()
    }).subscribe({
      next: (qm) => {
        this.quickMessages.update(list => list.some(m => m.id === qm.id) ? list : [qm, ...list]);
      }
    });
  }

  startVoiceCall(): void {
    const item = this.selectedOrder();
    if (!item || this.startingCall()) return;
    this.startingCall.set(true);
    this.api.startCall({
      orderId: item.order.id,
      customerLanguage: this.customerLanguage(),
      partnerLanguage: item.partner?.preferredLanguage || 'hi-IN',
      autoDetectEnabled: this.autoDetect()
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

  isInCart(name: string): boolean {
    return this.selectedProducts.has(name);
  }

  toggleProduct(p: { name: string; price: number }): void {
    if (this.selectedProducts.has(p.name)) this.selectedProducts.delete(p.name);
    else this.selectedProducts.add(p.name);
  }

  cartTotal(): number {
    return this.catalog
      .filter(p => this.selectedProducts.has(p.name))
      .reduce((sum, p) => sum + p.price, 0);
  }

  placeOrder(): void {
    if (this.cartTotal() === 0 || this.placingOrder()) return;
    this.placingOrder.set(true);
    const items = Array.from(this.selectedProducts).join(', ');
    this.api.createOrder({
      customerId: this.selectedOrder()?.customer?.id,
      itemsSummary: items,
      totalAmount: this.cartTotal(),
      paymentMode: this.newOrderPayment
    }).subscribe({
      next: (created) => {
        this.placingOrder.set(false);
        this.orders.update(list => [created, ...list]);
        this.setSelectedOrder(created);
      },
      error: () => this.placingOrder.set(false)
    });
  }

  askInboundSample(lang: string, query: string): void {
    this.inboundQuery = query;
    this.submitInbound(lang);
  }

  submitInbound(overrideLang?: string): void {
    const q = this.inboundQuery.trim();
    if (!q || this.askingInbound()) return;
    this.askingInbound.set(true);
    this.api.submitInboundQuery({
      customerName: this.selectedOrder()?.customer?.name || 'Priya Sundaram',
      orderCode: this.selectedOrder()?.order.orderCode,
      queryText: q,
      preferredLanguage: overrideLang || this.customerLanguage()
    }).subscribe({
      next: (ticket) => {
        this.lastInboundReply.set(ticket);
        this.askingInbound.set(false);
        this.inboundQuery = '';
        this.speech.speak(ticket.aiResponseLocalized, ticket.detectedLanguage);
      },
      error: () => this.askingInbound.set(false)
    });
  }

  loadCallHistory(): void {
    this.api.getCalls().subscribe({
      next: calls => this.callHistory.set(calls),
      error: () => {}
    });
  }

  getLangName(code: string): string {
    return this.languages().find(l => l.code === code)?.name || code;
  }

  getLangLabel(code: string): string {
    const l = this.languages().find(x => x.code === code);
    return l ? `${l.name} (${l.nativeName})` : code;
  }
}
