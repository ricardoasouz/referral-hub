import { HttpInterceptorFn } from '@angular/common/http';

const HEADER = 'X-Correlation-Id';

/**
 * Tags every API call with a correlation id. The backend logs it on every line, copies it into the
 * Kafka event, and returns it in the response, so one id traces a click all the way to the GP notification.
 */
export const correlationIdInterceptor: HttpInterceptorFn = (request, next) => {
  if (!request.url.startsWith('/api') || request.headers.has(HEADER)) {
    return next(request);
  }
  return next(request.clone({ setHeaders: { [HEADER]: newCorrelationId() } }));
};

export function newCorrelationId(): string {
  // randomUUID needs a secure context (https or localhost); fall back elsewhere.
  if (typeof crypto !== 'undefined' && typeof crypto.randomUUID === 'function') {
    return crypto.randomUUID();
  }
  return `ui-${Date.now().toString(36)}-${Math.random().toString(36).slice(2, 10)}`;
}
