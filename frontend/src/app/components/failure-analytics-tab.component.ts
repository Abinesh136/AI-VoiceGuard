import { CommonModule } from '@angular/common';
import { Component, Input, OnChanges } from '@angular/core';
import { ChartConfiguration } from 'chart.js';
import {
  AgentCallStat,
  ComponentBreakdown,
  TrendsResponse,
} from '../models/voiceguard.models';
import { ChartCanvasComponent } from './chart-canvas.component';

const PALETTE = ['#2563eb', '#dc2626', '#d97706', '#7c3aed', '#059669', '#0891b2', '#64748b'];

@Component({
  selector: 'app-failure-analytics-tab',
  standalone: true,
  imports: [CommonModule, ChartCanvasComponent],
  template: `
    <div class="charts-grid">
      <div class="card">
        <div class="card-header">
          <h3 class="card-title">Component-Wise Failure Distribution</h3>
        </div>
        <app-chart-canvas type="bar" [data]="componentChartData" />
      </div>

      <div class="card">
        <div class="card-header">
          <h3 class="card-title">Failure Category Distribution</h3>
        </div>
        <app-chart-canvas type="doughnut" [data]="categoryChartData" />
      </div>
    </div>

    <div class="charts-grid">
      <div class="card">
        <div class="card-header">
          <h3 class="card-title">Daily Failure Rate Trend (%)</h3>
        </div>
        <app-chart-canvas type="line" [data]="dailyFailureChartData" />
      </div>

      <div class="card">
        <div class="card-header">
          <h3 class="card-title">Language-Wise Failure Breakdown</h3>
        </div>
        <app-chart-canvas type="bar" [data]="languageChartData" />
      </div>
    </div>

    <div class="card">
      <div class="card-header">
        <h3 class="card-title">Agent-Wise Performance & Failure Statistics</h3>
      </div>
      <div class="table-wrap">
        <table>
          <thead>
            <tr>
              <th>Agent ID</th>
              <th>Total Calls</th>
              <th>Successful</th>
              <th>Failed / Dropped</th>
              <th>Failure Rate</th>
              <th>Avg Duration</th>
              <th>Avg Latency</th>
            </tr>
          </thead>
          <tbody>
            @for (a of agents; track a.agentId) {
              <tr>
                <td class="mono">{{ a.agentId }}</td>
                <td>{{ a.totalCalls }}</td>
                <td style="color: var(--success)">{{ a.successfulCalls }}</td>
                <td style="color: var(--danger)">{{ a.failedCalls }}</td>
                <td>
                  <span
                    class="badge"
                    [class.badge-danger]="a.failureRatePercent > 30"
                    [class.badge-warning]="a.failureRatePercent <= 30"
                  >
                    {{ a.failureRatePercent }}%
                  </span>
                </td>
                <td>{{ a.avgDurationSeconds }}s</td>
                <td>{{ a.avgLatencyMs }} ms</td>
              </tr>
            }
          </tbody>
        </table>
      </div>
    </div>
  `,
})
export class FailureAnalyticsTabComponent implements OnChanges {
  @Input() components: ComponentBreakdown | null = null;
  @Input() trends: TrendsResponse | null = null;
  @Input() agents: AgentCallStat[] = [];

  componentChartData: ChartConfiguration['data'] = { labels: [], datasets: [] };
  categoryChartData: ChartConfiguration['data'] = { labels: [], datasets: [] };
  dailyFailureChartData: ChartConfiguration['data'] = { labels: [], datasets: [] };
  languageChartData: ChartConfiguration['data'] = { labels: [], datasets: [] };

  ngOnChanges(): void {
    const byComp = this.components?.byComponent ?? [];
    this.componentChartData = {
      labels: byComp.map((c) => c.component),
      datasets: [
        {
          label: 'Failures',
          data: byComp.map((c) => c.failureCount),
          backgroundColor: '#dc2626',
          borderRadius: 6,
        },
      ],
    };

    const byCat = this.components?.byCategory ?? [];
    this.categoryChartData = {
      labels: byCat.map((c) => c.category),
      datasets: [
        {
          data: byCat.map((c) => c.failureCount),
          backgroundColor: byCat.map((_, i) => PALETTE[i % PALETTE.length]),
        },
      ],
    };

    const daily = this.trends?.dailyTrends ?? [];
    this.dailyFailureChartData = {
      labels: daily.map((d) => d.period),
      datasets: [
        {
          label: 'Failed Calls',
          data: daily.map((d) => d.failedCalls),
          borderColor: '#dc2626',
          tension: 0.3,
        },
        {
          label: 'Failure Rate %',
          data: daily.map((d) => Number(d.failureRatePercent)),
          borderColor: '#d97706',
          tension: 0.3,
        },
      ],
    };

    const byLang = this.components?.byLanguage ?? [];
    this.languageChartData = {
      labels: byLang.map((l) => l.language),
      datasets: [
        {
          label: 'Total Calls',
          data: byLang.map((l) => l.totalCalls),
          backgroundColor: '#94a3b8',
          borderRadius: 4,
        },
        {
          label: 'Failed Calls',
          data: byLang.map((l) => l.failedCalls),
          backgroundColor: '#dc2626',
          borderRadius: 4,
        },
      ],
    };
  }
}
