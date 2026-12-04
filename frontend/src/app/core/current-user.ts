import { Injectable, signal } from '@angular/core';

const STORAGE_KEY = 'referral-hub.clinician';
const DEFAULT_NAME = 'Dr Demo Clinician';

/**
 * The clinician name recorded in the audit trail. Authentication is out of scope for this demo
 * (see the backlog), so the name is typed in the header and remembered in this browser.
 */
@Injectable({ providedIn: 'root' })
export class CurrentUser {
  readonly name = signal(readStoredName());

  set(name: string): void {
    const trimmed = name.trim() || DEFAULT_NAME;
    this.name.set(trimmed);
    try {
      localStorage.setItem(STORAGE_KEY, trimmed);
    } catch {
      // Storage can be unavailable (private mode, embedded views); the name still works for this session.
    }
  }
}

function readStoredName(): string {
  try {
    return localStorage.getItem(STORAGE_KEY) || DEFAULT_NAME;
  } catch {
    return DEFAULT_NAME;
  }
}
