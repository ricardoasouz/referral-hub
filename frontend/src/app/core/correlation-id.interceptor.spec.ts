import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';

import { correlationIdInterceptor } from './correlation-id.interceptor';

describe('correlationIdInterceptor', () => {
  it('tags API calls, and only API calls, with a correlation id', () => {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([correlationIdInterceptor])),
        provideHttpClientTesting(),
      ],
    });
    const http = TestBed.inject(HttpClient);
    const controller = TestBed.inject(HttpTestingController);

    http.get('/api/referrals').subscribe();
    http.get('/favicon.ico').subscribe();

    const apiCall = controller.expectOne('/api/referrals');
    const otherCall = controller.expectOne('/favicon.ico');
    expect(apiCall.request.headers.get('X-Correlation-Id')).toMatch(/^[A-Za-z0-9-]{1,64}$/);
    expect(otherCall.request.headers.has('X-Correlation-Id')).toBe(false);
  });
});
