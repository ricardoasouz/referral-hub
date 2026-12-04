import { HttpErrorResponse, HttpHeaders } from '@angular/common/http';

import { errorLocation, isStaleVersion, toProblem } from './problem';

describe('toProblem', () => {
  it('reads RFC 9457 problem details and their errors', () => {
    const response = new HttpErrorResponse({
      status: 400,
      error: {
        type: 'https://referral-hub.example/problems/invalid-xml',
        title: 'XML message rejected',
        detail: 'The XML message does not match schema referral-v1.xsd.',
        errors: [
          {
            line: 7,
            column: 21,
            message: "cvc-datatype-valid.1.2.1: '09/09/1975' is not a valid value",
          },
        ],
      },
      headers: new HttpHeaders({ 'X-Correlation-Id': 'abc-123' }),
    });

    const problem = toProblem(response);

    expect(problem.title).toBe('XML message rejected');
    expect(problem.errors).toHaveLength(1);
    expect(errorLocation(problem.errors[0])).toBe('Line 7, column 21');
    expect(problem.correlationId).toBe('abc-123');
  });

  it('uses the field path for JSON validation errors', () => {
    expect(errorLocation({ field: 'patient.dateOfBirth', message: 'must be a past date' })).toBe(
      'patient.dateOfBirth',
    );
  });

  it('explains when the API cannot be reached', () => {
    expect(toProblem(new HttpErrorResponse({ status: 0 })).title).toBe('Service unavailable');
  });

  it('recognises a stale-version conflict', () => {
    const problem = toProblem(
      new HttpErrorResponse({
        status: 409,
        error: {
          type: 'https://referral-hub.example/problems/stale-version',
          title: 'Referral was changed',
        },
      }),
    );

    expect(isStaleVersion(problem)).toBe(true);
  });
});
