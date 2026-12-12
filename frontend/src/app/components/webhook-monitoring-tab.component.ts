import { CommonModule } from '@angular/common';
import { Component, Input, OnChanges, OnInit, SimpleChanges } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ChartConfiguration } from 'chart.js';
import { forkJoin } from 'rxjs';
import {
  PagedResponse,
  WebhookDto,
  WebhookSummary,
} from '../models/voiceguard.models';
import { VoiceGuardApiService } from '../services/voiceguard-api.service';
import { ChartCanvasComponent } from './chart-canvas.component';

@Component({
  selector: 'app-webhook-monitoring-tab',
  standalone: true,
  imports: [CommonModule, FormsModule, ChartCanvasComponent],
  template: `
    @if (msg) {
      <div class="alert alert-success">{{ msg }}</div>
    }
    @if (err) {
      <div class="alert alert-error">{{ err }}</div>
    }

    <div class="kpi-grid">
      <div class="kpi-card">
        <div class="kpi-label">Total Deliveries</div>
        <div class="kpi-value">{{ summary?.totalDeliveries ?? 0 }}</div>
      </div>
      <div class="kpi-card">
        <div class="kpi-label">Successful</div>
        <div class="kpi-value" style="color: var(--success)">
          {{ summary?.successfulDeliveries ?? 0 }}
        </div>
      </div>
      <div class="kpi-card">
        <div class="kpi-label">Failed / Timeouts</div>
        <div class="kpi-value" style="color: var(--danger)">
          {{ (summary?.failedDeliveries ?? 0) + (summary?.timeoutDeliveries ?? 0) }}
        </div>
        <div class="kpi-sub">Timeouts: {{ summary?.timeoutDeliveries ?? 0 }}</div>
      </div>
      <div class="kpi-card">
        <div class="kpi-label">Retry Attempts</div>
        <div class="kpi-value">{{ summary?.totalRetryAttempts ?? 0 }}</div>
        <div class="kpi-sub">Repeated Failures: {{ summary?.repeatedFailureCount ?? 0 }}</div>
      </div>
    </div>

    <div class="charts-grid">
      <div class="card">
        <div class="card-header">
          <h3 class="card-title">HTTP Error & Status Distribution</h3>
        </div>
        <app-chart-canvas type="bar" [data]="httpChartData" />
      </div>

      <div class="card">
        <div class="card-header">
          <h3 class="card-title">Failed Endpoints Summary</h3>
        </div>
        <div class="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Destination Endpoint</th>
                <th>Failures</th>
                <th>Total Retries</th>
              </tr>
            </thead>
            <tbody>
              @for (ep of summary?.failedEndpoints ?? []; track ep.endpoint) {
                <tr>
                  <td class="mono" style="font-size: 0.78rem">{{ ep.endpoint }}</td>
                  <td style="color: var(--danger); font-weight: 600">{{ ep.failureCount }}</td>
                  <td>{{ ep.totalRetries }}</td>
                </tr>
              } @empty {
                <tr>
                  <td colspan="3" style="text-align: center; color: var(--text-muted)">
                    No failed endpoints recorded.
                  </td>
                </tr>
              }
            </tbody>
          </table>
        </div>
      </div>
    </div>

    <div class="card">
      <div class="card-header">
        <h3 class="card-title">Webhook Delivery Logs ({{ webhooksPage.totalElements }})</h3>
        <div class="toolbar">
          <label style="font-size: 0.84rem; display: flex; align-items: center; gap: 6px">
            <input
              type="checkbox"
              name="showFailedOnly"
              [(ngModel)]="showFailedOnly"
              (ngModelChange)="onFilterToggle()"
            />
            Show failed / timeout only
          </label>
          <button class="btn btn-secondary" (click)="loadData()">Refresh</button>
        </div>
      </div>

      <div class="table-wrap">
        <table>
          <thead>
            <tr>
              <th>Webhook ID</th>
              <th>Call ID</th>
              <th>Endpoint</th>
              <th>HTTP</th>
              <th>Classification</th>
              <th>Retries</th>
              <th>Idempotency</th>
              <th>Action</th>
            </tr>
          </thead>
          <tbody>
            @for (w of webhooksPage.content; track w.webhookId) {
              <tr>
                <td class="mono">{{ w.webhookId }}</td>
                <td class="mono">{{ w.callId }}</td>
                <td style="max-width: 220px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap">
                  {{ w.destinationEndpoint }}
                </td>
                <td>{{ w.httpStatusCode ?? 'TIMEOUT' }}</td>
                <td>
                  <span
                    class="badge"
                    [class.badge-success]="w.deliveryStatus === 'SUCCESS'"
                    [class.badge-danger]="w.deliveryStatus !== 'SUCCESS'"
                  >
                    {{ w.failureClassification }}
                  </span>
                </td>
                <td>{{ w.retryCount }}</td>
                <td>
                  <span
                    class="badge"
                    [class.badge-info]="w.idempotentSafeToRetry"
                    [class.badge-warning]="!w.idempotentSafeToRetry"
                  >
                    {{ w.idempotentSafeToRetry ? 'Safe' : 'Unsafe' }}
                  </span>
                </td>
                <td>
                  @if (w.deliveryStatus !== 'SUCCESS') {
                    <button class="btn btn-secondary" (click)="retry(w.webhookId)">Retry</button>
                  }
                </td>
              </tr>
            }
          </tbody>
        </table>
      </div>

      <div class="pagination">
        <span>Page {{ webhooksPage.page + 1 }} of {{ totalPagesDisplay }}</span>
        <div class="toolbar">
          <button class="btn btn-secondary" [disabled]="page === 0" (click)="prevPage()">
            Previous
          </button>
          <button class="btn btn-secondary" [disabled]="webhooksPage.last" (click)="nextPage()">
            Next
          </button>
        </div>
      </div>
    </div>
  `,
})
export class WebhookMonitoringTabComponent implements OnInit, OnChanges {
  @Input() refreshTrigger = 0;

  summary: WebhookSummary | null = null;
  webhooksPage: PagedResponse<WebhookDto> = {
    content: [],
    page: 0,
    size: 12,
    totalElements: 0,
    totalPages: 0,
    last: true,
  };
  httpChartData: ChartConfiguration['data'] = { labels: [], datasets: [] };
  showFailedOnly = false;
  page = 0;
  msg = '';
  err = '';

  constructor(private readonly api: VoiceGuardApiService) {}

  get totalPagesDisplay(): number {
    return Math.max(1, this.webhooksPage.totalPages);
  }

  ngOnInit(): void {
    this.loadData();
  }

  ngOnChanges(changes: SimpleChanges): void {
    if (changes['refreshTrigger'] && !changes['refreshTrigger'].firstChange) {
      this.loadData();
    }
  }

  loadData(): void {
    this.err = '';
    forkJoin({
      sum: this.api.getWebhookSummary(),
      list: this.api.getWebhooks(this.page, 12, this.showFailedOnly),
    }).subscribe({
      next: ({ sum, list }) => {
        this.summary = sum;
        this.webhooksPage = list;
        const dist = sum.httpStatusDistribution ?? {};
        this.httpChartData = {
          labels: Object.keys(dist),
          datasets: [
            {
              label: 'Deliveries',
              data: Object.values(dist),
              backgroundColor: '#7c3aed',
              borderRadius: 6,
            },
          ],
        };
      },
      error: (e) => {
        this.err = e?.error?.message || e.message || 'Failed to load webhooks';
      },
    });
  }

  onFilterToggle(): void {
    this.page = 0;
    this.loadData();
  }

  prevPage(): void {
    if (this.page > 0) {
      this.page--;
      this.loadData();
    }
  }

  nextPage(): void {
    if (!this.webhooksPage.last) {
      this.page++;
      this.loadData();
    }
  }

  retry(webhookId: string): void {
    this.msg = '';
    this.err = '';
    this.api.retryWebhook(webhookId, true).subscribe({
      next: (updated) => {
        this.msg = `Webhook ${updated.webhookId} retried safely -> ${updated.deliveryStatus} (HTTP ${updated.httpStatusCode}).`;
        this.loadData();
      },
      error: (e) => {
        this.err = e?.error?.message || e.message || 'Webhook retry failed';
      },
    });
  }
}
