import { Component, input } from '@angular/core';

import { ApiError, Problem, errorLocation } from '../core/problem';

/** Shows an API problem: title, detail, the list of field or line errors, and the correlation id. */
@Component({
  selector: 'app-problem-message',
  template: `
    @if (problem(); as p) {
      <div class="problem" role="alert">
        <strong>{{ p.title }}</strong>
        @if (p.detail) {
          <p>{{ p.detail }}</p>
        }
        @if (p.errors.length) {
          <ul>
            @for (error of p.errors; track $index) {
              <li>
                @if (location(error); as where) {
                  <span class="where">{{ where }}:</span>
                }
                {{ error.message }}
              </li>
            }
          </ul>
        }
        @if (p.correlationId) {
          <p class="muted small">
            Correlation id: <code>{{ p.correlationId }}</code>
          </p>
        }
      </div>
    }
  `,
})
export class ProblemMessage {
  readonly problem = input<Problem | null>(null);

  protected location(error: ApiError): string {
    return errorLocation(error);
  }
}
