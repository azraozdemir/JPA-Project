import { Injectable, signal } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { ErrorDto } from '../shared/error-dto';


@Injectable({ providedIn: 'root' })
export class ErrorService {
  private readonly _message = signal<string | null>(null);
  readonly message = this._message.asReadonly();

  show(message: string): void {
    this._message.set(message);
  }

  clear(): void {
    this._message.set(null);
  }

  /** Wandelt eine HTTP-Fehlerantwort in einen verständlichen Text um. */
  static describe(error: HttpErrorResponse): string {
    if (error.status === 0) {
      return 'Der Server ist nicht erreichbar. Läuft das Backend auf Port 8080?';
    }
    const body = error.error as Partial<ErrorDto> | null;
    const serverText = typeof body?.message === 'string' ? body.message : null;
    const prefix = ErrorService.prefix(error.status);
    return serverText ? `${prefix}: ${serverText}` : `${prefix} (HTTP ${error.status})`;
  }

  private static prefix(status: number): string {
    switch (status) {
      case 400:
        return 'Ungültige Eingabe';
      case 404:
        return 'Nicht gefunden';
      case 409:
        return 'Nicht möglich';
      default:
        return status >= 500 ? 'Serverfehler' : 'Fehler';
    }
  }
}
