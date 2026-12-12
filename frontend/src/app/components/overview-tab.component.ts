import { CommonModule } from '@angular/common';
import { Component, EventEmitter, Input, OnChanges, Output } from '@angular/core';
import { ChartConfiguration } from 'chart.js';
import {
  AnalyticsSummary,
  LatencyAnalytics,
  TrendsResponse,
} from '../models/voiceguard.models';
import { ChartCanvasComponent } from './chart-canvas.component';

@Component({
  selector: 'app-overview-tab',
  standalone: true,
  imports: [CommonModule, ChartCanvasComponent],
  template: `
    @if (!summary) {
      <div class="card">Loading overview metrics...</div>
    } @else {
      <div class="kpi-grid">
        <div class="kpi-card">
          <div class="kpi-label">Total Calls</div>
          <div class="kpi-value">{{ summary.totalCalls }}</div>
          <div class="kpi-sub">Origin: {{ summary.dataOriginLabel }}</div>
        </div>
        <div class="kpi-card">
          <div class="kpi-label">Successful Calls</div>
          <div class="kpi-value" style="color: var(--success)">{{ summary.successfulCalls }}</div>
          <div class="kpi-sub">Success Rate: {{ summary.successPercentage }}%</div>
        </div>
        <div class="kpi-card">
          <div class="kpi-label">Failed / Dropped</div>
          <div class="kpi-value" style="color: var(--danger)">{{ summary.failedCalls }}</div>
          <div class="kpi-sub">
            Failure Rate: {{ summary.failurePercentage }}% ({{ summary.droppedCalls }} dropped)
          </div>
        </div>
        <div class="kpi-card">
          <div class="kpi-label">Avg Pipeline Latency</div>
          <div class="kpi-value">{{ summary.averageLatencyMs }} ms</div>
          <div class="kpi-sub">Avg Duration: {{ summary.averageCallDurationSeconds }}s</div>
        </div>
        <div class="kpi-card">
          <div class="kpi-label">Open Incidents</div>
          <div class="kpi-value" style="color: var(--warning)">{{ summary.openIncidents }}</div>
          <div class="kpi-sub">Top Category: {{ summary.topFailureCategory }}</div>
        </div>
        <div class="kpi-card">
          <div class="kpi-label">High-Latency & Webhooks</div>
          <div class="kpi-value">{{ summary.highLatencyCalls }}</div>
          <div class="kpi-sub">Webhook Failures: {{ summary.webhookFailureCount }}</div>
        </div>
      </div>

      <div class="charts-grid">
        <div class="card">
          <div class="card-header">
            <h3 class="card-title">Daily Call Volume vs Failures</h3>
          </div>
          <app-chart-canvas type="line" [data]="trendChartData" />
        </div>

        <div class="card">
          <div class="card-header">
            <h3 class="card-title">Average Stage Latency (ms)</h3>
            <span class="badge badge-info">
              SLA Threshold: {{ latency?.highLatencyThresholdMs ?? 1500 }} ms
            </span>
          </div>
          <app-chart-canvas type="bar" [data]="latencyChartData" />
        </div>
      </div>

      <div class="card">
        <div class="card-header">
          <h3 class="card-title">Top High-Latency Calls (Above SLA & Global Average)</h3>
        </div>
        <div class="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Call ID</th>
                <th>Agent</th>
                <th>Language</th>
                <th>Status</th>
                <th>Duration</th>
                <th>Total Latency</th>
              </tr>
            </thead>
            <tbody>
              @for (c of highLatencyRows; track c.callId) {
                <tr class="clickable" (click)="selectCall.emit(c.callId)">
                  <td class="mono">{{ c.callId }}</td>
                  <td>{{ c.agentId }}</td>
                  <td>{{ c.language }}</td>
                  <td>
                    <span
                      class="badge"
                      [class.badge-success]="c.callStatus === 'SUCCESS'"
                      [class.badge-danger]="c.callStatus !== 'SUCCESS'"
                    >
                      {{ c.callStatus }}
                    </span>
                  </td>
                  <td>{{ c.durationSeconds }}s</td>
                  <td><strong>{{ c.totalLatencyMs }} ms</strong></td>
                </tr>
              } @empty {
                <tr>
                  <td colspan="6" style="text-align: center; color: var(--text-muted)">
                    No high-latency calls recorded.
                  </td>
                </tr>
              }
            </tbody>
          </table>
        </div>
      </div>
    }
  `,
})
export class OverviewTabComponent implements OnChanges {
  @Input() summary: AnalyticsSummary | null = null;
  @Input() trends: TrendsResponse | null = null;
  @Input() latency: LatencyAnalytics | null = null;
  @Output() selectCall = new EventEmitter<string>();

  trendChartData: ChartConfiguration['data'] = { labels: [], datasets: [] };
  latencyChartData: ChartConfiguration['data'] = { labels: [], datasets: [] };
  highLatencyRows: NonNullable<LatencyAnalytics['highLatencyCalls']> = [];

  ngOnChanges(): void {
    const daily = this.trends?.dailyTrends ?? [];
    this.trendChartData = {
      labels: daily.map((d) => d.period),
      datasets: [
        {
          label: 'Successful',
          data: daily.map((d) => d.successfulCalls),
          borderColor: '#059669',
          backgroundColor: 'rgba(5, 150, 105, 0.16)',
          fill: true,
          tension: 0.3,
        },
        {
          label: 'Failed / Dropped',
          data: daily.map((d) => d.failedCalls),
          borderColor: '#dc2626',
          backgroundColor: 'rgba(220, 38, 38, 0.16)',
          fill: true,
          tension: 0.3,
        },
      ],
    };

    const byComp = this.latency?.avgLatencyByComponentMs ?? {};
    this.latencyChartData = {
      labels: Object.keys(byComp),
      datasets: [
        {
          label: 'Avg Latency (ms)',
          data: Object.values(byComp).map(Number),
          backgroundColor: '#2563eb',
          borderRadius: 6,
        },
      ],
    };

    this.highLatencyRows = (this.latency?.highLatencyCalls ?? []).slice(0, 8);
  }
}
