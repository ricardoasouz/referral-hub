import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

import {
  CompleteRequest,
  CreateReferralRequest,
  PageResponse,
  ReferralDetail,
  ReferralStats,
  ReferralSummary,
  RejectRequest,
  ScheduleRequest,
  SlaReportResult,
  TriageRequest,
  WorklistFilter,
} from './referral.models';

/** Thin client for /api/referrals and /api/reports. Errors surface as HttpErrorResponse (see core/problem.ts). */
@Injectable({ providedIn: 'root' })
export class ReferralApi {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = '/api/referrals';

  search(filter: WorklistFilter, page = 0, size = 20): Observable<PageResponse<ReferralSummary>> {
    let params = new HttpParams().set('page', page).set('size', size);
    if (filter.status) {
      params = params.set('status', filter.status);
    }
    if (filter.priority) {
      params = params.set('priority', filter.priority);
    }
    if (filter.specialty) {
      params = params.set('specialty', filter.specialty);
    }
    if (filter.overdue) {
      params = params.set('overdue', true);
    }
    return this.http.get<PageResponse<ReferralSummary>>(this.baseUrl, { params });
  }

  stats(): Observable<ReferralStats> {
    return this.http.get<ReferralStats>(`${this.baseUrl}/stats`);
  }

  get(id: string): Observable<ReferralDetail> {
    return this.http.get<ReferralDetail>(`${this.baseUrl}/${encodeURIComponent(id)}`);
  }

  createJson(request: CreateReferralRequest): Observable<ReferralDetail> {
    return this.http.post<ReferralDetail>(this.baseUrl, request);
  }

  /** Same endpoint as JSON; the Content-Type header routes it to the XML gateway. */
  createXml(xml: string): Observable<ReferralDetail> {
    return this.http.post<ReferralDetail>(this.baseUrl, xml, {
      headers: { 'Content-Type': 'application/xml' },
    });
  }

  triage(id: string, request: TriageRequest): Observable<ReferralDetail> {
    return this.http.post<ReferralDetail>(
      `${this.baseUrl}/${encodeURIComponent(id)}/triage`,
      request,
    );
  }

  schedule(id: string, request: ScheduleRequest): Observable<ReferralDetail> {
    return this.http.post<ReferralDetail>(
      `${this.baseUrl}/${encodeURIComponent(id)}/schedule`,
      request,
    );
  }

  complete(id: string, request: CompleteRequest): Observable<ReferralDetail> {
    return this.http.post<ReferralDetail>(
      `${this.baseUrl}/${encodeURIComponent(id)}/complete`,
      request,
    );
  }

  reject(id: string, request: RejectRequest): Observable<ReferralDetail> {
    return this.http.post<ReferralDetail>(
      `${this.baseUrl}/${encodeURIComponent(id)}/reject`,
      request,
    );
  }

  runSlaReport(date?: string): Observable<SlaReportResult> {
    const params = date ? new HttpParams().set('date', date) : undefined;
    return this.http.post<SlaReportResult>('/api/reports/sla-breaches', null, { params });
  }
}
