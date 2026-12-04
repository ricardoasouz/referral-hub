import { DatePipe } from '@angular/common';
import { Component, OnInit, computed, inject, input, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { Observable } from 'rxjs';

import { CurrentUser } from '../../core/current-user';
import { Problem, isStaleVersion, toProblem } from '../../core/problem';
import { ProblemMessage } from '../../shared/problem-message';
import { CHANNEL_LABELS, PRIORITY_LABELS, SPECIALTY_LABELS, STATUS_LABELS } from '../labels';
import { ReferralApi } from '../referral-api';
import { PRIORITIES, Priority, ReferralDetail } from '../referral.models';

/** One referral: details, the actions its status allows, the audit trail and the GP notifications. */
@Component({
  selector: 'app-referral-detail-page',
  imports: [DatePipe, ReactiveFormsModule, RouterLink, ProblemMessage],
  templateUrl: './referral-detail-page.html',
  styleUrl: './referral-detail-page.css',
})
export class ReferralDetailPage implements OnInit {
  /** Bound from the :id route parameter (withComponentInputBinding). */
  readonly id = input.required<string>();

  private readonly api = inject(ReferralApi);
  private readonly fb = inject(NonNullableFormBuilder);
  protected readonly user = inject(CurrentUser);

  protected readonly priorities = PRIORITIES;
  protected readonly statusLabels = STATUS_LABELS;
  protected readonly priorityLabels = PRIORITY_LABELS;
  protected readonly specialtyLabels = SPECIALTY_LABELS;
  protected readonly channelLabels = CHANNEL_LABELS;

  protected readonly referral = signal<ReferralDetail | null>(null);
  protected readonly loadProblem = signal<Problem | null>(null);
  protected readonly actionProblem = signal<Problem | null>(null);
  protected readonly busy = signal(false);

  protected readonly canTriage = computed(() => this.referral()?.status === 'RECEIVED');
  protected readonly canSchedule = computed(() => this.referral()?.status === 'TRIAGED');
  protected readonly canComplete = computed(() => this.referral()?.status === 'SCHEDULED');
  protected readonly canReject = computed(() => {
    const status = this.referral()?.status;
    return status === 'RECEIVED' || status === 'TRIAGED';
  });
  protected readonly staleVersion = computed(() => {
    const problem = this.actionProblem();
    return problem !== null && isStaleVersion(problem);
  });

  protected readonly triageForm = this.fb.group({
    priority: this.fb.control<Priority>('ROUTINE', Validators.required),
    note: ['', Validators.maxLength(1000)],
  });

  protected readonly scheduleForm = this.fb.group({
    appointmentDate: [isoDate(7), Validators.required],
  });

  protected readonly rejectForm = this.fb.group({
    reason: ['', [Validators.required, Validators.maxLength(500)]],
  });

  ngOnInit(): void {
    this.load();
  }

  protected load(): void {
    this.loadProblem.set(null);
    this.actionProblem.set(null);
    this.api.get(this.id()).subscribe({
      next: (referral) => this.show(referral),
      error: (error: unknown) => this.loadProblem.set(toProblem(error)),
    });
  }

  protected triage(referral: ReferralDetail): void {
    const { priority, note } = this.triageForm.getRawValue();
    this.run(
      this.api.triage(referral.id, {
        priority,
        note: note.trim() || null,
        clinician: this.user.name(),
        version: referral.version,
      }),
    );
  }

  protected schedule(referral: ReferralDetail): void {
    this.run(
      this.api.schedule(referral.id, {
        appointmentDate: this.scheduleForm.getRawValue().appointmentDate,
        clinician: this.user.name(),
        version: referral.version,
      }),
    );
  }

  protected complete(referral: ReferralDetail): void {
    this.run(
      this.api.complete(referral.id, { clinician: this.user.name(), version: referral.version }),
    );
  }

  protected reject(referral: ReferralDetail): void {
    this.run(
      this.api.reject(referral.id, {
        reason: this.rejectForm.getRawValue().reason.trim(),
        clinician: this.user.name(),
        version: referral.version,
      }),
    );
  }

  private run(request: Observable<ReferralDetail>): void {
    this.busy.set(true);
    this.actionProblem.set(null);
    request.subscribe({
      next: (referral) => {
        this.show(referral);
        this.busy.set(false);
      },
      error: (error: unknown) => {
        this.actionProblem.set(toProblem(error));
        this.busy.set(false);
      },
    });
  }

  private show(referral: ReferralDetail): void {
    this.referral.set(referral);
    this.triageForm.reset({ priority: referral.priority, note: '' });
    this.rejectForm.reset({ reason: '' });
  }
}

/** Today plus a number of days, as yyyy-MM-dd in the browser's time zone. */
function isoDate(daysFromToday: number): string {
  const date = new Date();
  date.setDate(date.getDate() + daysFromToday);
  const month = String(date.getMonth() + 1).padStart(2, '0');
  const day = String(date.getDate()).padStart(2, '0');
  return `${date.getFullYear()}-${month}-${day}`;
}
