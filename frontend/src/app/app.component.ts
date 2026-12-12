import { CommonModule } from '@angular/common';
import { Component, OnDestroy, OnInit } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { forkJoin } from 'rxjs';
import {
  AgentCallStat,
  AnalyticsSummary,
  AuthUser,
  ComponentBreakdown,
  LatencyAnalytics,
  SystemHealth,
  TrendsResponse,
} from './models/voiceguard.models';
import { AuthService } from './services/auth.service';
import { StreamService } from './services/stream.service';
import { VoiceGuardApiService } from './services/voiceguard-api.service';
import { OverviewTabComponent } from './components/overview-tab.component';
import { FailureAnalyticsTabComponent } from './components/failure-analytics-tab.component';
import { CallInvestigationTabComponent } from './components/call-investigation-tab.component';
import { RcaReportsTabComponent } from './components/rca-reports-tab.component';
import { WebhookMonitoringTabComponent } from './components/webhook-monitoring-tab.component';
import { SimulationTabComponent } from './components/simulation-tab.component';
import { LiveStreamTabComponent } from './components/live-stream-tab.component';
import { LiveCallTabComponent } from './components/live-call-tab.component';

type TabId = 'overview' | 'live-call' | 'stream' | 'analytics' | 'calls' | 'rca' | 'webhooks' | 'simulation';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [
    CommonModule,
    FormsModule,
    OverviewTabComponent,
    LiveCallTabComponent,
    LiveStreamTabComponent,
    FailureAnalyticsTabComponent,
    CallInvestigationTabComponent,
    RcaReportsTabComponent,
    WebhookMonitoringTabComponent,
    SimulationTabComponent,
  ],
  template: `
    @if (checkingAuth) {
      <div class="login-wrapper">
        <div class="login-card">Connecting to VoiceGuard...</div>
      </div>
    } @else if (!user) {
      <div class="login-wrapper">
        <div class="login-card">
          <div style="display: flex; align-items: center; gap: 10px; margin-bottom: 16px">
            <div class="brand-icon">VG</div>
            <div>
              <h2 style="margin: 0; font-size: 1.25rem">VoiceGuard</h2>
              <div style="font-size: 0.8rem; color: var(--text-muted)">
                AI Call Failure Detection &amp; RCA Console
              </div>
            </div>
          </div>

          @if (authError) {
            <div class="alert alert-error" style="margin-bottom: 12px">{{ authError }}</div>
          }

          <form (ngSubmit)="login()" style="display: flex; flex-direction: column; gap: 12px">
            <label style="font-size: 0.84rem; font-weight: 600">
              Username (admin or analyst)
              <input
                class="input"
                name="username"
                style="width: 100%; margin-top: 4px"
                [(ngModel)]="username"
                required
              />
            </label>
            <label style="font-size: 0.84rem; font-weight: 600">
              Password
              <input
                type="password"
                class="input"
                name="password"
                style="width: 100%; margin-top: 4px"
                [(ngModel)]="password"
                placeholder="Configured in .env / server startup log"
                required
              />
            </label>
            <button type="submit" class="btn btn-primary" style="justify-content: center; margin-top: 4px">
              Sign In
            </button>
          </form>

          <p style="font-size: 0.76rem; color: var(--text-muted); margin-top: 16px; margin-bottom: 0">
            Simulated monitoring environment. Uses Spring Security HTTP Basic authentication with ADMIN and ANALYST roles.
          </p>
        </div>
      </div>
    } @else {
      <div class="app-shell">
        <aside class="sidebar">
          <div class="brand">
            <div class="brand-icon">VG</div>
            <div>
              <div class="brand-title">VoiceGuard</div>
              <div class="brand-sub">Voice AI Observability</div>
            </div>
          </div>

          <nav class="nav-list">
            @for (t of tabs; track t.id) {
              <button
                class="nav-item"
                [class.active]="activeTab === t.id"
                (click)="activeTab = t.id"
              >
                {{ t.label }}
              </button>
            }
          </nav>

          <div class="sidebar-footer">
            <div class="user-chip">
              <div>
                <div style="color: #fff; font-weight: 600">{{ user.username }}</div>
                <div style="font-size: 0.72rem">{{ isAdmin ? 'ADMIN' : 'ANALYST' }}</div>
              </div>
              <button
                class="btn btn-secondary"
                style="padding: 5px 8px; font-size: 0.75rem"
                (click)="logout()"
                title="Sign Out"
              >
                Logout
              </button>
            </div>
            <div>Simulated Call &amp; Event Dataset</div>
          </div>
        </aside>

        <div class="main-area">
          <header class="topbar">
            <h1 class="topbar-title">{{ activeTabLabel }}</h1>
            <div class="topbar-meta">
              <span class="sim-pill">SIMULATED DATA MODE</span>
              @if (health) {
                <span
                  class="badge"
                  [class.badge-success]="health.databaseStatus === 'UP'"
                  [class.badge-danger]="health.databaseStatus !== 'UP'"
                >
                  DB: {{ health.databaseStatus }}
                </span>
              }
              <button class="btn btn-secondary" (click)="refreshAll()">Refresh</button>
            </div>
          </header>

          <main class="content">
            @if (loadError) {
              <div class="alert alert-error">{{ loadError }}</div>
            }

            @if (activeTab === 'overview') {
              <app-overview-tab
                [summary]="summary"
                [trends]="trends"
                [latency]="latency"
                (selectCall)="inspectCall($event)"
              />
            }
            @if (activeTab === 'live-call') {
              <app-live-call-tab
                (dataChanged)="refreshAll()"
                (inspectCall)="inspectCall($event)"
              />
            }
            @if (activeTab === 'stream') {
              <app-live-stream-tab (selectCall)="inspectCall($event)" />
            }
            @if (activeTab === 'analytics') {
              <app-failure-analytics-tab
                [components]="components"
                [trends]="trends"
                [agents]="agents"
              />
            }
            @if (activeTab === 'calls') {
              <app-call-investigation-tab
                [initialCallId]="selectedCallId"
                (rcaGenerated)="onRcaGenerated()"
              />
            }
            @if (activeTab === 'rca') {
              <app-rca-reports-tab
                [currentUsername]="user.username"
                [refreshTrigger]="refreshTrigger"
                (inspectCall)="inspectCall($event)"
              />
            }
            @if (activeTab === 'webhooks') {
              <app-webhook-monitoring-tab [refreshTrigger]="refreshTrigger" />
            }
            @if (activeTab === 'simulation') {
              <app-simulation-tab
                [isAdmin]="isAdmin"
                (dataChanged)="refreshAll()"
                (inspectCall)="inspectCall($event)"
              />
            }
          </main>
        </div>
      </div>
    }
  `,
})
export class AppComponent implements OnInit, OnDestroy {
  readonly tabs: { id: TabId; label: string }[] = [
    { id: 'overview', label: 'Overview' },
    { id: 'live-call', label: 'Live Call Console' },
    { id: 'stream', label: 'Live Stream' },
    { id: 'analytics', label: 'Failure Analytics' },
    { id: 'calls', label: 'Call Investigation' },
    { id: 'rca', label: 'RCA Reports' },
    { id: 'webhooks', label: 'Webhook Monitoring' },
    { id: 'simulation', label: 'Simulation Lab' },
  ];

  user: AuthUser | null = null;
  username = 'admin';
  password = '';
  authError = '';
  checkingAuth = true;

  activeTab: TabId = 'overview';
  selectedCallId = '';
  refreshTrigger = 0;

  summary: AnalyticsSummary | null = null;
  components: ComponentBreakdown | null = null;
  trends: TrendsResponse | null = null;
  agents: AgentCallStat[] = [];
  latency: LatencyAnalytics | null = null;
  health: SystemHealth | null = null;
  loadError = '';

  constructor(
    private readonly auth: AuthService,
    private readonly api: VoiceGuardApiService,
    private readonly streamService: StreamService
  ) {}

  get isAdmin(): boolean {
    return this.auth.isAdmin();
  }

  get activeTabLabel(): string {
    return this.tabs.find((t) => t.id === this.activeTab)?.label ?? 'VoiceGuard';
  }

  ngOnInit(): void {
    if (!this.auth.getToken()) {
      this.checkingAuth = false;
      return;
    }
    this.api.getCurrentUser().subscribe({
      next: (me) => {
        this.user = me;
        this.auth.setUser(me);
        this.checkingAuth = false;
        this.streamService.connect();
        this.loadDashboardData();
      },
      error: () => {
        this.auth.clear();
        this.checkingAuth = false;
      },
    });
  }

  login(): void {
    this.authError = '';
    this.auth.setCredentials(this.username.trim(), this.password);
    this.api.getCurrentUser().subscribe({
      next: (me) => {
        this.user = me;
        this.auth.setUser(me);
        this.password = '';
        this.streamService.connect();
        this.loadDashboardData();
      },
      error: (err) => {
        this.auth.clear();
        this.authError =
          err.status === 401
            ? 'Invalid username or password.'
            : err?.error?.message || err.message || 'Authentication failed.';
      },
    });
  }

  logout(): void {
    this.streamService.disconnect();
    this.streamService.clearEvents();
    this.auth.clear();
    this.user = null;
    this.summary = null;
  }

  ngOnDestroy(): void {
    this.streamService.disconnect();
  }

  inspectCall(callId: string): void {
    this.selectedCallId = callId;
    this.activeTab = 'calls';
  }

  refreshAll(): void {
    this.refreshTrigger++;
    this.loadDashboardData();
  }

  onRcaGenerated(): void {
    this.refreshTrigger++;
    this.loadDashboardData();
  }

  loadDashboardData(): void {
    this.loadError = '';
    forkJoin({
      summary: this.api.getSummary(),
      components: this.api.getComponents(),
      trends: this.api.getTrends(),
      agents: this.api.getAgents(),
      latency: this.api.getLatency(),
      health: this.api.getSystemHealth(),
    }).subscribe({
      next: (res) => {
        this.summary = res.summary;
        this.components = res.components;
        this.trends = res.trends;
        this.agents = res.agents;
        this.latency = res.latency;
        this.health = res.health;
      },
      error: (e) => {
        this.loadError = e?.error?.message || e.message || 'Failed to load dashboard data';
      },
    });
  }
}
