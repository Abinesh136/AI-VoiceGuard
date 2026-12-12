import { CommonModule } from '@angular/common';
import { Component, EventEmitter, Input, OnChanges, OnInit, Output, SimpleChanges } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { PagedResponse, RcaReportDto } from '../models/voiceguard.models';
import { VoiceGuardApiService } from '../services/voiceguard-api.service';

@Component({
  selector: 'app-rca-reports-tab',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <div class="split-grid">
      <div class="card">
        <div class="card-header">
          <h3 class="card-title">RCA Investigation Reports ({{ reportsPage.totalElements }})</h3>
          <form class="toolbar" (ngSubmit)="onSearch()">
            <input
              class="input"
              name="search"
              placeholder="Search report/call/cause..."
              [(ngModel)]="search"
              style="width: 185px"
            />
            <select
              class="select"
              name="statusFilter"
              [(ngModel)]="statusFilter"
              (ngModelChange)="onFilterChange()"
            >
              <option value="">All Statuses</option>
              <option value="OPEN">OPEN</option>
              <option value="UNDER_INVESTIGATION">UNDER_INVESTIGATION</option>
              <option value="ROOT_CAUSE_IDENTIFIED">ROOT_CAUSE_IDENTIFIED</option>
              <option value="RESOLVED">RESOLVED</option>
            </select>
            <button type="submit" class="btn btn-secondary">Search</button>
          </form>
        </div>

        <div class="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Report ID</th>
                <th>Call ID</th>
                <th>Component</th>
                <th>Severity</th>
                <th>Status</th>
                <th>Verified</th>
              </tr>
            </thead>
            <tbody>
              @for (r of reportsPage.content; track r.reportId) {
                <tr
                  class="clickable"
                  [class.selected-row]="selected?.reportId === r.reportId"
                  (click)="selectReport(r)"
                >
                  <td class="mono">{{ r.reportId }}</td>
                  <td class="mono">{{ r.callId }}</td>
                  <td>{{ r.affectedComponent }}</td>
                  <td>
                    <span
                      class="badge"
                      [class.badge-danger]="r.severity === 'CRITICAL' || r.severity === 'HIGH'"
                      [class.badge-warning]="r.severity !== 'CRITICAL' && r.severity !== 'HIGH'"
                    >
                      {{ r.severity }}
                    </span>
                  </td>
                  <td>
                    <span
                      class="badge"
                      [class.badge-success]="r.resolutionStatus === 'RESOLVED'"
                      [class.badge-info]="r.resolutionStatus !== 'RESOLVED'"
                    >
                      {{ r.resolutionStatus }}
                    </span>
                  </td>
                  <td>{{ r.humanVerified ? 'Human Verified' : 'Automated' }}</td>
                </tr>
              } @empty {
                <tr>
                  <td colspan="6" style="text-align: center; color: var(--text-muted)">
                    No RCA reports found.
                  </td>
                </tr>
              }
            </tbody>
          </table>
        </div>

        <div class="pagination">
          <span>Page {{ reportsPage.page + 1 }} of {{ totalPagesDisplay }}</span>
          <div class="toolbar">
            <button class="btn btn-secondary" [disabled]="page === 0" (click)="prevPage()">
              Previous
            </button>
            <button class="btn btn-secondary" [disabled]="reportsPage.last" (click)="nextPage()">
              Next
            </button>
          </div>
        </div>
      </div>

      <div class="card">
        <div class="card-header">
          <h3 class="card-title">RCA Detail & Human Verification</h3>
          @if (selected) {
            <div class="toolbar">
              <button class="btn btn-secondary" (click)="inspectCall.emit(selected.callId)">
                View Call Trace
              </button>
              <button class="btn btn-primary" (click)="downloadPdf(selected.reportId)">
                Export PDF
              </button>
            </div>
          }
        </div>

        @if (msg) {
          <div class="alert alert-success" style="margin-bottom: 12px">{{ msg }}</div>
        }
        @if (err) {
          <div class="alert alert-error" style="margin-bottom: 12px">{{ err }}</div>
        }

        @if (!selected) {
          <p style="color: var(--text-muted); font-size: 0.88rem">
            Select an RCA report to inspect automated suspected causes, supporting evidence, update resolution status, attach analyst notes, or export PDF.
          </p>
        } @else {
          <div style="display: flex; flex-direction: column; gap: 14px">
            <div class="transcript-box">
              <div>
                <strong>{{ selected.reportId }}</strong> | Call:
                <span class="mono">{{ selected.callId }}</span> | Confidence:
                <strong>{{ selected.confidenceScore }}%</strong>
              </div>
              <div><strong>Problem:</strong> {{ selected.problemDescription }}</div>
              <div><strong>Automated Suspected Cause:</strong> {{ selected.suspectedRootCause }}</div>
              <div>
                <strong>Human-Verified Cause:</strong>
                @if (selected.verifiedRootCause) {
                  <span>{{ selected.verifiedRootCause }}</span>
                } @else {
                  <em style="color: var(--text-muted)">Pending analyst verification</em>
                }
              </div>
              <div><strong>Recommended Action:</strong> {{ selected.recommendedAction }}</div>
              <div>
                <strong>Supporting Evidence:</strong>
                <pre style="margin: 4px 0 0; white-space: pre-wrap; font-family: inherit; font-size: 0.8rem">{{
                  selected.supportingEvidence
                }}</pre>
              </div>
            </div>

            <form (ngSubmit)="updateStatus()" style="display: flex; flex-direction: column; gap: 8px">
              <strong style="font-size: 0.88rem">Update Investigation Status</strong>
              <select class="select" name="newStatus" [(ngModel)]="newStatus">
                <option value="OPEN">OPEN</option>
                <option value="UNDER_INVESTIGATION">UNDER_INVESTIGATION</option>
                <option value="ROOT_CAUSE_IDENTIFIED">ROOT_CAUSE_IDENTIFIED</option>
                <option value="RESOLVED">RESOLVED</option>
              </select>
              <input
                class="input"
                name="verifiedRootCause"
                placeholder="Human-verified root cause..."
                [(ngModel)]="verifiedRootCause"
              />
              <input
                class="input"
                name="verificationResults"
                placeholder="Verification results (e.g., replay test passed)..."
                [(ngModel)]="verificationResults"
              />
              <button type="submit" class="btn btn-primary" style="align-self: flex-start">
                Save Status & Verification
              </button>
            </form>

            <form (ngSubmit)="addNote()" style="display: flex; flex-direction: column; gap: 8px">
              <strong style="font-size: 0.88rem">
                Investigation Notes ({{ selected.notes.length }})
              </strong>
              @for (n of selected.notes; track n.id) {
                <div class="timeline-item" style="padding: 8px 10px">
                  <div style="font-size: 0.78rem; font-weight: 600">
                    {{ n.author }} {{ n.verificationNote ? '(Verification)' : '' }}
                  </div>
                  <div style="font-size: 0.82rem; margin-top: 2px">{{ n.noteContent }}</div>
                </div>
              }
              <textarea
                class="textarea"
                name="noteContent"
                rows="2"
                placeholder="Add analyst investigation note..."
                [(ngModel)]="noteContent"
              ></textarea>
              <div style="display: flex; justify-content: space-between; align-items: center">
                <label style="font-size: 0.82rem; display: flex; align-items: center; gap: 6px">
                  <input
                    type="checkbox"
                    name="isVerificationNote"
                    [(ngModel)]="isVerificationNote"
                  />
                  Mark as verification note
                </label>
                <button type="submit" class="btn btn-secondary">Add Note</button>
              </div>
            </form>
          </div>
        }
      </div>
    </div>
  `,
})
export class RcaReportsTabComponent implements OnInit, OnChanges {
  @Input() currentUsername = 'analyst';
  @Input() refreshTrigger = 0;
  @Output() inspectCall = new EventEmitter<string>();

  reportsPage: PagedResponse<RcaReportDto> = {
    content: [],
    page: 0,
    size: 10,
    totalElements: 0,
    totalPages: 0,
    last: true,
  };
  statusFilter = '';
  search = '';
  page = 0;
  selected: RcaReportDto | null = null;

  newStatus = 'RESOLVED';
  verifiedRootCause = '';
  verificationResults = '';

  noteContent = '';
  isVerificationNote = true;

  msg = '';
  err = '';

  constructor(private readonly api: VoiceGuardApiService) {}

  get totalPagesDisplay(): number {
    return Math.max(1, this.reportsPage.totalPages);
  }

  ngOnInit(): void {
    this.loadReports();
  }

  ngOnChanges(changes: SimpleChanges): void {
    if (changes['refreshTrigger'] && !changes['refreshTrigger'].firstChange) {
      this.loadReports();
    }
  }

  loadReports(): void {
    this.err = '';
    this.api
      .getRcaReports({ status: this.statusFilter, search: this.search, page: this.page, size: 10 })
      .subscribe({
        next: (data) => {
          this.reportsPage = data;
          if (this.selected) {
            const refreshed = data.content.find((r) => r.reportId === this.selected?.reportId);
            if (refreshed) this.selected = refreshed;
          }
        },
        error: (e) => {
          this.err = e?.error?.message || e.message || 'Failed to load RCA reports';
        },
      });
  }

  onSearch(): void {
    this.page = 0;
    this.loadReports();
  }

  onFilterChange(): void {
    this.page = 0;
    this.loadReports();
  }

  prevPage(): void {
    if (this.page > 0) {
      this.page--;
      this.loadReports();
    }
  }

  nextPage(): void {
    if (!this.reportsPage.last) {
      this.page++;
      this.loadReports();
    }
  }

  selectReport(r: RcaReportDto): void {
    this.selected = r;
    this.newStatus = r.resolutionStatus;
    this.verifiedRootCause = r.verifiedRootCause || '';
    this.verificationResults = r.verificationResults || '';
    this.msg = '';
    this.err = '';
  }

  updateStatus(): void {
    if (!this.selected) return;
    this.msg = '';
    this.err = '';
    this.api
      .updateRcaStatus(this.selected.reportId, {
        resolutionStatus: this.newStatus,
        verifiedRootCause: this.verifiedRootCause,
        verificationResults: this.verificationResults,
      })
      .subscribe({
        next: (updated) => {
          this.selected = updated;
          this.msg = `Report ${updated.reportId} updated to ${updated.resolutionStatus}.`;
          this.loadReports();
        },
        error: (e) => {
          this.err = e?.error?.message || e.message || 'Failed to update status';
        },
      });
  }

  addNote(): void {
    if (!this.selected || !this.noteContent.trim()) return;
    this.msg = '';
    this.err = '';
    this.api
      .addRcaNote(this.selected.reportId, {
        author: this.currentUsername || 'analyst',
        noteContent: this.noteContent,
        verificationNote: this.isVerificationNote,
      })
      .subscribe({
        next: () => {
          this.noteContent = '';
          this.msg = 'Investigation note added.';
          this.loadReports();
        },
        error: (e) => {
          this.err = e?.error?.message || e.message || 'Failed to add note';
        },
      });
  }

  downloadPdf(reportId: string): void {
    this.api.downloadRcaPdf(reportId).subscribe({
      next: (blob) => {
        const url = window.URL.createObjectURL(blob);
        const a = document.createElement('a');
        a.href = url;
        a.download = `voiceguard-rca-${reportId}.pdf`;
        document.body.appendChild(a);
        a.click();
        a.remove();
        window.URL.revokeObjectURL(url);
      },
      error: (e) => {
        this.err = e?.error?.message || e.message || 'PDF download failed';
      },
    });
  }
}
