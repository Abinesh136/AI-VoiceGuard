import { Component } from '@angular/core';
import { CustomerComponent } from '../customer/customer.component';
import { PartnerComponent } from '../partner/partner.component';

@Component({
  selector: 'app-split-demo',
  standalone: true,
  imports: [CustomerComponent, PartnerComponent],
  template: `
    <div class="demo-banner card">
      <div>
        <strong>Split-Screen Live Translation Playground</strong>
        <p>Select any of the 8 Indian languages on each side (e.g., Tamil on Left ⇄ Hindi on Right, or Telugu ⇄ Kannada) and send quick messages or launch a live AI-translated voice call.</p>
      </div>
      <span class="pill pill-emerald">Real-Time WebSocket Sync</span>
    </div>
    <div class="split-grid">
      <div>
        <div class="col-label">Customer View</div>
        <app-customer [compactMode]="true" />
      </div>
      <div>
        <div class="col-label">Delivery Partner View</div>
        <app-partner [compactMode]="true" />
      </div>
    </div>
  `,
  styles: [`
    .demo-banner {
      padding: 14px 18px;
      margin-bottom: 18px;
      display: flex;
      justify-content: space-between;
      align-items: center;
      gap: 12px;
      flex-wrap: wrap;
    }
    .demo-banner p { margin: 3px 0 0; font-size: 0.82rem; color: var(--text-secondary); }
    .split-grid {
      display: grid;
      grid-template-columns: 1fr 1fr;
      gap: 22px;
      align-items: start;
    }
    .col-label {
      font-size: 0.78rem;
      font-weight: 800;
      text-transform: uppercase;
      letter-spacing: 0.05em;
      color: var(--text-muted);
      margin-bottom: 8px;
    }
    @media (max-width: 920px) {
      .split-grid { grid-template-columns: 1fr; }
    }
  `]
})
export class SplitDemoComponent {}
