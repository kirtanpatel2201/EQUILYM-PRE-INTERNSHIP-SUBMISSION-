/**
 * Topic: PrimeNG 17
 * Sub-topics covered: Buttons, tables, dialogs, dropdowns, toast, pagination and component styling
 * Reference: https://v17.primeng.org/autocomplete
 * Duration: 3 or 4 Days
 *
 * Study notes:
 * - In PrimeNG 17, import each component module directly into standalone components (e.g. ButtonModule, TableModule).
 * - Include provideAnimations() / provideAnimationsAsync() in app.config.ts for Dialog, Dropdown, and Toast animations.
 * - Provide MessageService (from 'primeng/api') either at root or component level to trigger <p-toast> alerts.
 * - Component styling: use styleClass / [style] props or scoped CSS rules (avoid fragile global overrides).
 * - Note on severity: PrimeNG 17.18+ uses 'warning' on buttons/tags (earlier v17 patches used 'warn').
 */

import { Component, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';

// PrimeNG 17 component & service imports
import { ButtonModule } from 'primeng/button';
import { TableModule } from 'primeng/table';
import { DialogModule } from 'primeng/dialog';
import { DropdownModule } from 'primeng/dropdown';
import { ToastModule } from 'primeng/toast';
import { InputTextModule } from 'primeng/inputtext';
import { TagModule } from 'primeng/tag';
import { MessageService } from 'primeng/api';

export type SubmissionStatus = 'Pending' | 'Submitted' | 'Graded';

export interface SubmissionRow {
  id: number;
  title: string;
  course: string;
  status: SubmissionStatus;
  dueDate: string;
}

interface SelectOption {
  label: string;
  value: SubmissionStatus;
}

@Component({
  selector: 'app-primeng-submissions',
  standalone: true,
  imports: [
    CommonModule,
    FormsModule,
    ButtonModule,
    TableModule,
    DialogModule,
    DropdownModule,
    ToastModule,
    InputTextModule,
    TagModule,
  ],
  providers: [MessageService],
  template: `
    <!-- Toast notifications container -->
    <p-toast position="top-right" />

    <section class="page-shell">
      <header class="toolbar">
        <h2>CampusDesk Submissions (PrimeNG 17)</h2>
        <p-button
          label="New Submission"
          icon="pi pi-plus"
          (onClick)="openCreateDialog()"
        />
      </header>

      <!-- Filter dropdown + PrimeNG Table with built-in pagination and sorting -->
      <div class="filter-bar">
        <label for="statusFilter">Filter by status:</label>
        <p-dropdown
          inputId="statusFilter"
          [options]="statusOptions"
          [(ngModel)]="selectedStatusFilter"
          optionLabel="label"
          optionValue="value"
          placeholder="All Statuses"
          [showClear]="true"
          [style]="{ minWidth: '13rem' }"
        />
      </div>

      <p-table
        [value]="filteredSubmissions"
        [paginator]="true"
        [rows]="5"
        [rowsPerPageOptions]="[5, 10, 20]"
        [showCurrentPageReport]="true"
        currentPageReportTemplate="Showing {first} to {last} of {totalRecords} submissions"
        styleClass="p-datatable-striped p-datatable-sm custom-table"
      >
        <ng-template pTemplate="header">
          <tr>
            <th pSortableColumn="course">Course <p-sortIcon field="course" /></th>
            <th pSortableColumn="title">Title <p-sortIcon field="title" /></th>
            <th>Status</th>
            <th pSortableColumn="dueDate">Due Date <p-sortIcon field="dueDate" /></th>
            <th>Actions</th>
          </tr>
        </ng-template>

        <ng-template pTemplate="body" let-row>
          <tr>
            <td>{{ row.course }}</td>
            <td>{{ row.title }}</td>
            <td>
              <p-tag [value]="row.status" [severity]="getSeverity(row.status)" />
            </td>
            <td>{{ row.dueDate }}</td>
            <td>
              <p-button
                label="Mark Submitted"
                size="small"
                severity="success"
                [text]="true"
                [disabled]="row.status !== 'Pending'"
                (onClick)="markAsSubmitted(row)"
              />
            </td>
          </tr>
        </ng-template>

        <ng-template pTemplate="emptymessage">
          <tr>
            <td colspan="5">No submissions match the selected status filter.</td>
          </tr>
        </ng-template>
      </p-table>

      <!-- Modal dialog for creating a new submission -->
      <p-dialog
        header="Add Submission"
        [(visible)]="dialogVisible"
        [modal]="true"
        [style]="{ width: '28rem' }"
        [draggable]="false"
      >
        <div class="dialog-form">
          <div class="form-row">
            <label for="newTitle">Title</label>
            <input pInputText id="newTitle" [(ngModel)]="draftTitle" placeholder="e.g. Routing Lab" />
          </div>

          <div class="form-row">
            <label for="newCourse">Course</label>
            <input pInputText id="newCourse" [(ngModel)]="draftCourse" placeholder="e.g. CS301" />
          </div>

          <div class="form-row">
            <label for="newStatus">Status</label>
            <p-dropdown
              inputId="newStatus"
              [options]="statusOptions"
              [(ngModel)]="draftStatus"
              optionLabel="label"
              optionValue="value"
              [style]="{ width: '100%' }"
            />
          </div>
        </div>

        <ng-template pTemplate="footer">
          <p-button
            label="Cancel"
            severity="secondary"
            [text]="true"
            (onClick)="dialogVisible = false"
          />
          <p-button
            label="Save"
            icon="pi pi-check"
            (onClick)="saveSubmission()"
          />
        </ng-template>
      </p-dialog>
    </section>
  `,
  styles: [
    `
      .page-shell {
        padding: 1.25rem;
        background: #f8fafc;
        border-radius: 8px;
      }
      .toolbar {
        display: flex;
        justify-content: space-between;
        align-items: center;
        gap: 1rem;
        margin-bottom: 1rem;
      }
      .filter-bar {
        display: flex;
        align-items: center;
        gap: 0.75rem;
        margin-bottom: 1rem;
      }
      .dialog-form {
        display: grid;
        gap: 0.9rem;
      }
      .form-row {
        display: grid;
        gap: 0.35rem;
      }
      :host ::ng-deep .custom-table {
        border: 1px solid #e2e8f0;
        border-radius: 6px;
        overflow: hidden;
      }
    `,
  ],
})
export class PrimengSubmissionsComponent {
  private readonly messageService = inject(MessageService);

  readonly statusOptions: SelectOption[] = [
    { label: 'Pending', value: 'Pending' },
    { label: 'Submitted', value: 'Submitted' },
    { label: 'Graded', value: 'Graded' },
  ];

  selectedStatusFilter: SubmissionStatus | null = null;
  dialogVisible = false;

  draftTitle = '';
  draftCourse = 'CS301';
  draftStatus: SubmissionStatus = 'Pending';

  submissions: SubmissionRow[] = [
    { id: 1, course: 'CS301', title: 'Semantic HTML Page', status: 'Graded', dueDate: '2026-12-22' },
    { id: 2, course: 'CS301', title: 'CSS Responsive Dashboard', status: 'Submitted', dueDate: '2026-12-24' },
    { id: 3, course: 'CS301', title: 'Signals Credit Planner', status: 'Pending', dueDate: '2026-12-26' },
    { id: 4, course: 'CS304', title: 'Vitest Service Suite', status: 'Pending', dueDate: '2026-12-28' },
    { id: 5, course: 'CS309', title: 'Git Branching Exercise', status: 'Graded', dueDate: '2026-12-29' },
    { id: 6, course: 'CS309', title: 'Pull Request Review Lab', status: 'Pending', dueDate: '2026-12-30' },
  ];

  get filteredSubmissions(): SubmissionRow[] {
    if (!this.selectedStatusFilter) {
      return this.submissions;
    }
    return this.submissions.filter((item) => item.status === this.selectedStatusFilter);
  }

  getSeverity(status: SubmissionStatus): 'success' | 'info' | 'warning' {
    switch (status) {
      case 'Graded':
        return 'success';
      case 'Submitted':
        return 'info';
      case 'Pending':
        return 'warning';
    }
  }

  openCreateDialog(): void {
    this.draftTitle = '';
    this.draftCourse = 'CS301';
    this.draftStatus = 'Pending';
    this.dialogVisible = true;
  }

  saveSubmission(): void {
    const cleanTitle = this.draftTitle.trim();
    if (!cleanTitle) {
      this.messageService.add({
        severity: 'warn',
        summary: 'Validation',
        detail: 'Please enter a submission title before saving.',
      });
      return;
    }
    const nextId =
      this.submissions.length > 0 ? Math.max(...this.submissions.map((s) => s.id)) + 1 : 1;

    this.submissions = [
      ...this.submissions,
      {
        id: nextId,
        course: this.draftCourse.trim() || 'CS301',
        title: cleanTitle,
        status: this.draftStatus,
        dueDate: '2026-12-31',
      },
    ];
    this.dialogVisible = false;
    this.messageService.add({
      severity: 'success',
      summary: 'Saved',
      detail: `"${cleanTitle}" added to the tracker.`,
    });
  }

  markAsSubmitted(row: SubmissionRow): void {
    this.submissions = this.submissions.map((item) =>
      item.id === row.id ? { ...item, status: 'Submitted' } : item
    );
    this.messageService.add({
      severity: 'info',
      summary: 'Updated',
      detail: `${row.title} marked as Submitted.`,
    });
  }
}
