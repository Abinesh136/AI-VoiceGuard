import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';

@Component({
  selector: 'app-use-cases',
  standalone: true,
  imports: [RouterLink],
  template: `
    <div class="uc-wrap">
      <div class="uc-hero card">
        <div>
          <span class="pill pill-brand">ConvoZen Reference Use Cases in QuickVaani</span>
          <h1>How the 3 AI Use Cases Differ in This Project</h1>
          <p>
            QuickVaani adapts ConvoZen's three core conversational AI use cases into an Indian quick-commerce
            multilingual delivery ecosystem across <strong>8 Indian languages</strong>.
          </p>
        </div>
        <div class="hero-actions">
          <a routerLink="/ops" class="btn btn-primary btn-sm">Open Live Ops Console</a>
          <a routerLink="/demo" class="btn btn-outline btn-sm">Open Split Live Demo</a>
        </div>
      </div>

      <!-- 3 Side-by-Side Use Case Cards -->
      <div class="uc-grid">
        <!-- Use Case 1 -->
        <article class="card uc-card uc-red">
          <div class="uc-top">
            <span class="pill pill-danger">Use Case 1 • Reactive Risk Guard</span>
            <a href="https://convozen.ai/use-cases/escalation-monitoring" target="_blank" rel="noopener" class="ref-link">ConvoZen Ref ↗</a>
          </div>
          <h2>Escalation Monitoring</h2>
          <p class="uc-goal">
            <strong>Objective:</strong> Detect angry, high-risk delivery calls in real time before they turn into cancellations, churn, or social-media complaints.
          </p>
          <ul class="uc-list">
            <li><strong>When it runs:</strong> Continuously during live Customer ⇄ Partner voice calls.</li>
            <li><strong>What it monitors:</strong> Sharp sentiment drops, late-delivery frustration, refund/cancellation demands, and legal/social-media threats in all 8 languages.</li>
            <li><strong>AI Action:</strong> Flags severity (<code>HIGH</code>/<code>CRITICAL</code>), recommends Next-Best-Action, and triggers <strong>1-click AI-to-Human Supervisor Handoff</strong> with full translated context.</li>
            <li><strong>Database & Engine:</strong> <code>escalation_alerts</code> + <code>AiIntelligenceService</code>.</li>
          </ul>
          <div class="uc-foot">
            <a routerLink="/ops" class="btn btn-danger btn-sm">Test in Escalation Monitor →</a>
          </div>
        </article>

        <!-- Use Case 2 -->
        <article class="card uc-card uc-amber">
          <div class="uc-top">
            <span class="pill pill-amber">Use Case 2 • Payment & Compliance</span>
            <a href="https://convozen.ai/use-cases/collections" target="_blank" rel="noopener" class="ref-link">ConvoZen Ref ↗</a>
          </div>
          <h2>Collections (COD Resolution)</h2>
          <p class="uc-goal">
            <strong>Objective:</strong> Recover Cash-on-Delivery (COD) payments smoothly while enforcing polite, compliant rider communication at the doorstep.
          </p>
          <ul class="uc-list">
            <li><strong>When it runs:</strong> On every active COD order (e.g., ₹345) during rider outreach and doorstep handover.</li>
            <li><strong>What it monitors:</strong> 4 live compliance guardrails — Polite Greeting, Exact Amount Disclosure, UPI Link/Receipt Offered, and Promise-to-Pay (PTP) Logged — plus tone violations & disputes.</li>
            <li><strong>AI Action:</strong> Computes a live Compliance Score (0–100%), dispatches instant <strong>UPI Payment Links</strong>, logs PTP commitments, or routes billing disputes.</li>
            <li><strong>Database & Engine:</strong> <code>cod_collections</code> + <code>CodCollectionsService</code>.</li>
          </ul>
          <div class="uc-foot">
            <a routerLink="/partner" class="btn btn-amber btn-sm">Test COD Flow in Partner App →</a>
          </div>
        </article>

        <!-- Use Case 3 -->
        <article class="card uc-card uc-indigo">
          <div class="uc-top">
            <span class="pill pill-brand">Use Case 3 • 24/7 Self-Service Bot</span>
            <a href="https://convozen.ai/use-cases/inbound" target="_blank" rel="noopener" class="ref-link">ConvoZen Ref ↗</a>
          </div>
          <h2>Inbound Multilingual AI Support</h2>
          <p class="uc-goal">
            <strong>Objective:</strong> Instantly answer incoming customer delivery queries 24/7 in any of 8 Indian languages (plus Hinglish/Tanglish) with zero wait time.
          </p>
          <ul class="uc-list">
            <li><strong>When it runs:</strong> Whenever a customer initiates a support inquiry from the Customer App or Inbound Queue.</li>
            <li><strong>What it handles:</strong> Order tracking/ETA, missing or damaged item refunds, drop-pin/address updates, and COD/UPI questions.</li>
            <li><strong>AI Action:</strong> Auto-detects language & intent, answers natively in text + voice (<code>AI_RESOLVED</code>), or <strong>Smart-Routes</strong> complex claims to Refunds/Dispatch teams with a ticket ID.</li>
            <li><strong>Database & Engine:</strong> <code>inbound_tickets</code> + <code>InboundAiAgentService</code>.</li>
          </ul>
          <div class="uc-foot">
            <a routerLink="/customer" class="btn btn-primary btn-sm">Test Inbound AI in Customer App →</a>
          </div>
        </article>
      </div>

      <!-- Direct Comparison Table -->
      <section class="card comp-card">
        <h3>Key Differences at a Glance</h3>
        <div class="table-wrap">
          <table class="comp-table">
            <thead>
              <tr>
                <th>Dimension</th>
                <th>1. Escalation Monitoring</th>
                <th>2. Collections (COD)</th>
                <th>3. Inbound AI Support</th>
              </tr>
            </thead>
            <tbody>
              <tr>
                <td><strong>Direction & Trigger</strong></td>
                <td>Live monitoring of active Customer ⇄ Partner voice calls</td>
                <td>Outbound/doorstep COD payment recovery on COD orders</td>
                <td>Inbound customer-initiated help queries (voice or text)</td>
              </tr>
              <tr>
                <td><strong>Primary Problem Solved</strong></td>
                <td>Prevents angry customers from churning or escalating publicly</td>
                <td>Prevents COD payment delays, disputes, and rude script violations</td>
                <td>Eliminates support wait queues across 8 regional Indian languages</td>
              </tr>
              <tr>
                <td><strong>Core AI Signal</strong></td>
                <td>Real-time sentiment drop & risk trigger tags</td>
                <td>4-point compliance checklist, UPI/PTP status & dispute flags</td>
                <td>Multilingual language detection, intent NLU & policy KB reply</td>
              </tr>
              <tr>
                <td><strong>Primary Output</strong></td>
                <td>Supervisor Handoff with full translated context & Next-Best-Action</td>
                <td>Verified COD Payment / UPI Link + Compliance Score (%)</td>
                <td>Instant localized AI answer or Smart-Routed Support Ticket</td>
              </tr>
              <tr>
                <td><strong>Main Screen in App</strong></td>
                <td>Call Overlay + Ops Console (Escalation Monitor)</td>
                <td>Delivery Partner App + Ops Console (COD Guardrails)</td>
                <td>Customer App (24/7 AI Support) + Ops Console (Inbound Queue)</td>
              </tr>
            </tbody>
          </table>
        </div>
      </section>
    </div>
  `,
  styles: [`
    .uc-wrap { display: flex; flex-direction: column; gap: 20px; }
    .uc-hero {
      padding: 22px 24px;
      display: flex;
      justify-content: space-between;
      align-items: center;
      gap: 16px;
      flex-wrap: wrap;
      background: linear-gradient(135deg, #ffffff 0%, #eef2ff 100%);
    }
    .uc-hero h1 { margin: 8px 0 6px; font-size: 1.5rem; font-weight: 800; letter-spacing: -0.02em; }
    .uc-hero p { margin: 0; color: var(--text-secondary); font-size: 0.9rem; max-width: 720px; }
    .hero-actions { display: flex; gap: 8px; flex-wrap: wrap; }

    .uc-grid { display: grid; grid-template-columns: repeat(3, 1fr); gap: 18px; }
    .uc-card {
      padding: 20px;
      display: flex;
      flex-direction: column;
      gap: 12px;
      border-top: 4px solid var(--brand);
    }
    .uc-red { border-top-color: var(--danger); }
    .uc-amber { border-top-color: var(--amber); }
    .uc-indigo { border-top-color: var(--brand); }

    .uc-top { display: flex; justify-content: space-between; align-items: center; gap: 8px; }
    .ref-link { font-size: 0.75rem; font-weight: 700; color: var(--brand); text-decoration: none; }
    .ref-link:hover { text-decoration: underline; }
    .uc-card h2 { margin: 0; font-size: 1.15rem; font-weight: 800; }
    .uc-goal { margin: 0; font-size: 0.85rem; color: var(--text-secondary); line-height: 1.5; }

    .uc-list {
      margin: 0;
      padding-left: 18px;
      display: flex;
      flex-direction: column;
      gap: 8px;
      font-size: 0.82rem;
      color: var(--text-secondary);
      line-height: 1.45;
      flex: 1;
    }
    .uc-list code {
      background: #f1f5f9;
      padding: 1px 5px;
      border-radius: 5px;
      font-size: 0.76rem;
      color: var(--text-primary);
    }
    .uc-foot { padding-top: 6px; }
    .uc-foot a { text-decoration: none; width: 100%; }

    .comp-card { padding: 20px 22px; }
    .comp-card h3 { margin: 0 0 14px; font-size: 1.08rem; font-weight: 800; }
    .table-wrap { overflow-x: auto; }
    .comp-table { width: 100%; border-collapse: collapse; font-size: 0.84rem; }
    .comp-table th {
      text-align: left;
      padding: 11px 12px;
      background: var(--bg-subtle);
      border-bottom: 1.5px solid var(--border);
      font-size: 0.76rem;
      text-transform: uppercase;
      letter-spacing: 0.03em;
      color: var(--text-muted);
    }
    .comp-table td {
      padding: 12px;
      border-bottom: 1px solid var(--border);
      color: var(--text-secondary);
      vertical-align: top;
      line-height: 1.45;
    }
    .comp-table td strong { color: var(--text-primary); }

    @media (max-width: 1024px) {
      .uc-grid { grid-template-columns: 1fr; }
    }
  `]
})
export class UseCasesComponent {}
