import { Component, inject, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';

import { Problem, toProblem } from '../../core/problem';
import { ProblemMessage } from '../../shared/problem-message';
import { PRIORITY_LABELS, SPECIALTY_LABELS } from '../labels';
import { ReferralApi } from '../referral-api';
import { PRIORITIES, Priority, ReferralDetail, SPECIALTIES, Specialty } from '../referral.models';
import { invalidXmlMessage, validXmlMessage } from './sample-messages';

type Mode = 'form' | 'xml';

/**
 * Two ways in: a form that posts JSON, and a raw XML message as an older practice system would send it.
 * Both go to the same endpoint; the server validates JSON with Bean Validation and XML with the XSD first.
 */
@Component({
  selector: 'app-new-referral-page',
  imports: [ReactiveFormsModule, RouterLink, ProblemMessage],
  templateUrl: './new-referral-page.html',
  styleUrl: './new-referral-page.css',
})
export class NewReferralPage {
  private readonly api = inject(ReferralApi);
  private readonly router = inject(Router);
  private readonly fb = inject(NonNullableFormBuilder);

  protected readonly priorities = PRIORITIES;
  protected readonly specialties = SPECIALTIES;
  protected readonly priorityLabels = PRIORITY_LABELS;
  protected readonly specialtyLabels = SPECIALTY_LABELS;

  protected readonly mode = signal<Mode>('form');
  protected readonly busy = signal(false);
  protected readonly problem = signal<Problem | null>(null);
  protected readonly xml = signal(validXmlMessage(newMessageId()));

  // The same limits as the API, so most mistakes are caught before the request is sent.
  protected readonly form = this.fb.group({
    messageId: [
      newMessageId(),
      [Validators.required, Validators.maxLength(64), Validators.pattern(/^[A-Za-z0-9._-]+$/)],
    ],
    patient: this.fb.group({
      name: ['', [Validators.required, Validators.maxLength(120)]],
      dateOfBirth: ['', Validators.required],
      healthIdentifier: ['', [Validators.required, Validators.pattern(/^[A-Za-z0-9-]{4,32}$/)]],
    }),
    referrer: this.fb.group({
      name: ['', [Validators.required, Validators.maxLength(120)]],
      practiceCode: ['', [Validators.required, Validators.pattern(/^[A-Z0-9]{3,16}$/)]],
    }),
    specialty: this.fb.control<Specialty>('CARDIOLOGY', Validators.required),
    requestedPriority: this.fb.control<Priority>('ROUTINE', Validators.required),
    clinicalSummary: ['', [Validators.required, Validators.maxLength(4000)]],
  });

  protected setMode(mode: Mode): void {
    this.mode.set(mode);
    this.problem.set(null);
  }

  protected submitForm(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.send(() => this.api.createJson(this.form.getRawValue()));
  }

  protected submitXml(): void {
    this.send(() => this.api.createXml(this.xml()));
  }

  protected onXmlInput(event: Event): void {
    this.xml.set((event.target as HTMLTextAreaElement).value);
  }

  protected loadValidExample(): void {
    this.xml.set(validXmlMessage(newMessageId()));
    this.problem.set(null);
  }

  protected loadInvalidExample(): void {
    this.xml.set(invalidXmlMessage(newMessageId()));
    this.problem.set(null);
  }

  protected showError(path: string): boolean {
    const control = this.form.get(path);
    return !!control && control.invalid && (control.touched || control.dirty);
  }

  private send(request: () => ReturnType<ReferralApi['createJson']>): void {
    this.busy.set(true);
    this.problem.set(null);
    request().subscribe({
      next: (referral: ReferralDetail) => {
        this.busy.set(false);
        void this.router.navigate(['/referrals', referral.id]);
      },
      error: (error: unknown) => {
        this.problem.set(toProblem(error));
        this.busy.set(false);
      },
    });
  }
}

/** A fresh idempotency key per message, as a practice system would generate. */
function newMessageId(): string {
  return `GP-UI-${Date.now().toString(36).toUpperCase()}`;
}
