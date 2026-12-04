import { HttpErrorResponse } from '@angular/common/http';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { of, throwError } from 'rxjs';

import { ReferralApi } from '../referral-api';
import { ReferralDetail } from '../referral.models';
import { receivedReferral } from '../testing/fixtures';
import { ReferralDetailPage } from './referral-detail-page';

describe('ReferralDetailPage', () => {
  const api = {
    get: vi.fn(),
    triage: vi.fn(),
    schedule: vi.fn(),
    complete: vi.fn(),
    reject: vi.fn(),
  };

  beforeEach(async () => {
    Object.values(api).forEach((fn) => fn.mockReset());
    api.get.mockReturnValue(of(receivedReferral));
    await TestBed.configureTestingModule({
      imports: [ReferralDetailPage],
      providers: [provideRouter([]), { provide: ReferralApi, useValue: api }],
    }).compileComponents();
  });

  async function render() {
    const fixture = TestBed.createComponent(ReferralDetailPage);
    fixture.componentRef.setInput('id', receivedReferral.id);
    await fixture.whenStable();
    return fixture;
  }

  function actionTitles(element: HTMLElement): string[] {
    return Array.from(element.querySelectorAll('.actions h3')).map(
      (heading) => heading.textContent?.trim() ?? '',
    );
  }

  it('separates each status in the history from its time', async () => {
    const fixture = await render();
    const entry = (fixture.nativeElement as HTMLElement).querySelector('.timeline li');

    // Angular drops whitespace-only text between elements, which once rendered "Received1 Dec 2026".
    expect(entry?.textContent?.replace(/\s+/g, ' ').trim()).toMatch(/^Received \d{1,2} Dec 2026, /);
  });

  it('offers only the actions the status allows', async () => {
    const fixture = await render();

    expect(api.get).toHaveBeenCalledWith(receivedReferral.id);
    expect(actionTitles(fixture.nativeElement as HTMLElement)).toEqual(['Triage', 'Reject']);
  });

  it('sends the loaded version and moves to the next step', async () => {
    const triaged: ReferralDetail = {
      ...receivedReferral,
      status: 'TRIAGED',
      triagedPriority: 'SOON',
      version: 1,
    };
    api.triage.mockReturnValue(of(triaged));
    const fixture = await render();
    const element = fixture.nativeElement as HTMLElement;

    element.querySelector<HTMLButtonElement>('.actions form button[type=submit]')?.click();
    await fixture.whenStable();

    expect(api.triage).toHaveBeenCalledWith(
      receivedReferral.id,
      expect.objectContaining({ priority: 'SOON', version: 0 }),
    );
    expect(actionTitles(element)).toEqual(['Book appointment', 'Reject']);
  });

  it('offers a reload when someone else changed the referral first', async () => {
    api.triage.mockReturnValue(
      throwError(
        () =>
          new HttpErrorResponse({
            status: 409,
            error: {
              type: 'https://referral-hub.example/problems/stale-version',
              title: 'Referral was changed by someone else',
              detail: 'Reload and try again.',
            },
          }),
      ),
    );
    const fixture = await render();
    const element = fixture.nativeElement as HTMLElement;

    element.querySelector<HTMLButtonElement>('.actions form button[type=submit]')?.click();
    await fixture.whenStable();

    expect(element.textContent).toContain('Referral was changed by someone else');
    expect(element.textContent).toContain('Reload the latest version');
  });
});
