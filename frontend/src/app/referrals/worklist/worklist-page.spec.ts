import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { of } from 'rxjs';

import { ReferralApi } from '../referral-api';
import { stats, worklistPage } from '../testing/fixtures';
import { WorklistPage } from './worklist-page';

describe('WorklistPage', () => {
  const api = {
    search: vi.fn(),
    stats: vi.fn(),
    runSlaReport: vi.fn(),
  };

  beforeEach(async () => {
    api.search.mockReset().mockReturnValue(of(worklistPage));
    api.stats.mockReset().mockReturnValue(of(stats));
    api.runSlaReport.mockReset();
    await TestBed.configureTestingModule({
      imports: [WorklistPage],
      providers: [provideRouter([]), { provide: ReferralApi, useValue: api }],
    }).compileComponents();
  });

  it('lists referrals and flags the ones past their target', async () => {
    const fixture = TestBed.createComponent(WorklistPage);
    await fixture.whenStable();
    const element = fixture.nativeElement as HTMLElement;

    expect(element.querySelectorAll('tbody tr')).toHaveLength(2);
    expect(element.querySelectorAll('tbody .badge.overdue')).toHaveLength(1);
    expect(element.querySelector('tbody tr')?.textContent).toContain('RH-6F1C2A54');
    expect(element.querySelector('.tile-alert .tile-count')?.textContent?.trim()).toBe('1');
  });

  it('filters to overdue referrals when the "Past target" tile is clicked', async () => {
    const fixture = TestBed.createComponent(WorklistPage);
    await fixture.whenStable();

    (fixture.nativeElement as HTMLElement).querySelector<HTMLButtonElement>('.tile-alert')?.click();
    await fixture.whenStable();

    expect(api.search).toHaveBeenLastCalledWith(expect.objectContaining({ overdue: true }), 0);
  });

  it('shows the report result with a download link', async () => {
    api.runSlaReport.mockReturnValue(
      of({
        runDate: '2026-12-04',
        status: 'COMPLETED',
        rows: 4,
        downloadUrl: '/api/reports/sla-breaches/2026-12-04',
      }),
    );
    const fixture = TestBed.createComponent(WorklistPage);
    await fixture.whenStable();
    const element = fixture.nativeElement as HTMLElement;

    element.querySelector<HTMLButtonElement>('.report button')?.click();
    await fixture.whenStable();

    expect(element.querySelector('.report-result')?.textContent).toContain(
      '4 referral(s) past target',
    );
    expect(element.querySelector('.report-result a')?.getAttribute('href')).toBe(
      '/api/reports/sla-breaches/2026-12-04',
    );
  });
});
