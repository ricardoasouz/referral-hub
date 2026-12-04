import { HttpErrorResponse } from '@angular/common/http';

/** One entry of the API's "errors" list: a field path (JSON) or a line and column (XML). */
export interface ApiError {
  field?: string;
  line?: number;
  column?: number;
  message: string;
}

/** An RFC 9457 Problem Details response, normalised for display. */
export interface Problem {
  status: number;
  title: string;
  detail: string;
  type?: string;
  errors: ApiError[];
  correlationId?: string;
}

export function toProblem(error: unknown): Problem {
  if (!(error instanceof HttpErrorResponse)) {
    return { status: -1, title: 'Unexpected error', detail: String(error), errors: [] };
  }
  const correlationId = error.headers?.get('X-Correlation-Id') ?? undefined;
  if (error.status === 0) {
    return {
      status: 0,
      title: 'Service unavailable',
      detail: 'The API could not be reached. Check that the backend is running on port 8080.',
      errors: [],
    };
  }
  const body: unknown = error.error;
  if (isProblemBody(body)) {
    return {
      status: error.status,
      title: body.title ?? `Request failed (${error.status})`,
      detail: body.detail ?? '',
      type: body.type,
      errors: Array.isArray(body.errors) ? body.errors : [],
      correlationId: body.correlationId ?? correlationId,
    };
  }
  return {
    status: error.status,
    title: `Request failed (${error.status})`,
    detail: error.message,
    errors: [],
    correlationId,
  };
}

/** 409 because someone else changed the referral: the fix is to reload, not to retry. */
export function isStaleVersion(problem: Problem): boolean {
  return problem.type?.endsWith('/stale-version') ?? false;
}

export function errorLocation(error: ApiError): string {
  if (error.field) {
    return error.field;
  }
  if (error.line) {
    return error.column ? `Line ${error.line}, column ${error.column}` : `Line ${error.line}`;
  }
  return '';
}

interface ProblemBody {
  title?: string;
  detail?: string;
  type?: string;
  errors?: ApiError[];
  correlationId?: string;
}

function isProblemBody(body: unknown): body is ProblemBody {
  return typeof body === 'object' && body !== null && ('title' in body || 'detail' in body);
}
