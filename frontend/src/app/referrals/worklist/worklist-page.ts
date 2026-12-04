import { DatePipe } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { forkJoin } from 'rxjs';

import { Problem, toProblem } from '../../core/problem';
import { ProblemMessage } from '../../shared/problem-message';
import { PRIORITY_LABELS, SPECIALTY_LABELS, STATUS_LABELS } from '../labels';
import { ReferralApi } from '../referral-api';
import {
  EMPTY_FILTER,
  PRIORITIES,
  PageResponse,
  Priority,
  ReferralStats,
  ReferralStatus,
  ReferralSummary,
  SPECIALTIES,
  STATUSES,
  SlaReportResult,
  Specialty,
  WorklistFilter,
} from '../referral.models';

/** The triage worklist: open referrals closest to (or past) their waiting-time target come first. */
@Component({
  selector: 'app-worklist-page',
  imports: [DatePipe, RouterLink, ProblemMessage],
  templateUrl: './worklist-page.html',
  styleUrl: './worklist-page.css',
})
export class WorklistPage {
  private readonly api = inject(ReferralApi);

  protected readonly statuses = STATUSES;
  protected readonly priorities = PRIORITIES;
  protected readonly specialties = SPECIALTIES;
  protected readonly statusLabels = STATUS_LABELS;
  protected readonly priorityLabels = PRIORITY_LABELS;
  protected readonly specialtyLabels = SPECIALTY_LABELS;
  protected readonly tileStatuses: ReferralStatus[] = ['RECEIVED', 'TRIAGED', 'SCHEDULED'];

  protected readonly filter = signal<WorklistFilter>({ ...EMPTY_FILTER });
  protected readonly page = signal(0);
  protected readonly result = signal<PageResponse<ReferralSummary> | null>(null);
  protected readonly stats = signal<ReferralStats | null>(null);
  protected readonly loading = signal(false);
  protected readonly problem = signal<Problem | null>(null);

  protected readonly report = signal<SlaReportResult | null>(null);
  protected readonly reportProblem = signal<Problem | null>(null);
  protected readonly reportRunning = signal(false);

  protected readonly hasFilter = computed(() => {
    const f = this.filter();
    return !!(f.status || f.priority || f.specialty || f.overdue);
  });

  constructor() {
    this.load();
  }

  protected load(): void {
    this.loading.set(true);
    this.problem.set(null);
    forkJoin({
      page: this.api.search(this.filter(), this.page()),
      stats: this.api.stats(),
    }).subscribe({
      next: ({ page, stats }) => {
        this.result.set(page);
        this.stats.set(stats);
        this.loading.set(false);
      },
      error: (error: unknown) => {
        this.problem.set(toProblem(error));
        this.loading.set(false);
      },
    });
  }

  protected onStatusChange(event: Event): void {
    this.applyFilter({ status: selectValue(event) as ReferralStatus | '' });
  }

  protected onPriorityChange(event: Event): void {
    this.applyFilter({ priority: selectValue(event) as Priority | '' });
  }

  protected onSpecialtyChange(event: Event): void {
    this.applyFilter({ specialty: selectValue(event) as Specialty | '' });
  }

  protected onOverdueChange(event: Event): void {
    this.applyFilter({ overdue: (event.target as HTMLInputElement).checked });
  }

  protected showStatus(status: ReferralStatus): void {
    this.filter.set({ ...EMPTY_FILTER, status });
    this.page.set(0);
    this.load();
  }

  protected showOverdue(): void {
    this.filter.set({ ...EMPTY_FILTER, overdue: true });
    this.page.set(0);
    this.load();
  }

  protected clearFilter(): void {
    this.filter.set({ ...EMPTY_FILTER });
    this.page.set(0);
    this.load();
  }

  protected goToPage(page: number): void {
    this.page.set(page);
    this.load();
  }

  protected runReport(): void {
    this.reportRunning.set(true);
    this.reportProblem.set(null);
    this.api.runSlaReport().subscribe({
      next: (result) => {
        this.report.set(result);
        this.reportRunning.set(false);
      },
      error: (error: unknown) => {
        this.reportProblem.set(toProblem(error));
        this.reportRunning.set(false);
      },
    });
  }

  private applyFilter(patch: Partial<WorklistFilter>): void {
    this.filter.update((current) => ({ ...current, ...patch }));
    this.page.set(0);
    this.load();
  }
}

function selectValue(event: Event): string {
  return (event.target as HTMLSelectElement).value;
}
