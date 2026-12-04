import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';

import { ReferralApi } from './referral-api';
import { EMPTY_FILTER } from './referral.models';

describe('ReferralApi', () => {
  let api: ReferralApi;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    api = TestBed.inject(ReferralApi);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('sends only the filters that are set', () => {
    api.search({ ...EMPTY_FILTER, status: 'TRIAGED', overdue: true }, 2, 10).subscribe();

    const request = http.expectOne((r) => r.url === '/api/referrals');
    expect(request.request.params.get('status')).toBe('TRIAGED');
    expect(request.request.params.get('overdue')).toBe('true');
    expect(request.request.params.get('page')).toBe('2');
    expect(request.request.params.get('size')).toBe('10');
    expect(request.request.params.has('priority')).toBe(false);
    request.flush({ items: [], page: 2, size: 10, totalItems: 0, totalPages: 0 });
  });

  it('posts XML messages to the same endpoint with an XML content type', () => {
    api.createXml('<referral/>').subscribe();

    const request = http.expectOne('/api/referrals');
    expect(request.request.method).toBe('POST');
    expect(request.request.headers.get('Content-Type')).toBe('application/xml');
    expect(request.request.body).toBe('<referral/>');
    request.flush({});
  });

  it('sends the version with each action for optimistic locking', () => {
    api.complete('abc', { clinician: 'Dr Kelly', version: 3 }).subscribe();

    const request = http.expectOne('/api/referrals/abc/complete');
    expect(request.request.body).toEqual({ clinician: 'Dr Kelly', version: 3 });
    request.flush({});
  });

  it('runs the SLA report for a given date', () => {
    api.runSlaReport('2026-12-04').subscribe();

    const request = http.expectOne((r) => r.url === '/api/reports/sla-breaches');
    expect(request.request.method).toBe('POST');
    expect(request.request.params.get('date')).toBe('2026-12-04');
    request.flush({
      runDate: '2026-12-04',
      status: 'COMPLETED',
      rows: 0,
      downloadUrl: '/api/reports/sla-breaches/2026-12-04',
    });
  });
});
