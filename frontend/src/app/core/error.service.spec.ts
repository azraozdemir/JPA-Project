import { HttpErrorResponse } from '@angular/common/http';
import { ErrorService } from './error.service';

describe('ErrorService.describe', () => {
  const response = (status: number, error: unknown) => new HttpErrorResponse({ status, error });

  it('uses the server message from the JSON error format', () => {
    expect(
      ErrorService.describe(
        response(404, { status: 404, message: 'Raum mit ID 9 existiert nicht' }),
      ),
    ).toBe('Nicht gefunden: Raum mit ID 9 existiert nicht');
    expect(
      ErrorService.describe(response(409, { status: 409, message: 'Raum existiert bereits' })),
    ).toBe('Nicht möglich: Raum existiert bereits');
  });

  it('falls back to the status code without a JSON body', () => {
    expect(ErrorService.describe(response(500, 'kaputt'))).toBe('Serverfehler (HTTP 500)');
  });

  it('explains when the backend is not reachable', () => {
    expect(ErrorService.describe(response(0, null))).toContain('nicht erreichbar');
  });
});
