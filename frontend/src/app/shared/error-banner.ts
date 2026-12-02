import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { ErrorService } from '../core/error.service';

/** Zeigt die aktuelle Fehlermeldung des Servers an (einmal im Layout eingebunden). */
@Component({
  selector: 'app-error-banner',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    @if (errors.message(); as message) {
      <div class="error-banner" role="alert">
        <span>{{ message }}</span>
        <button type="button" (click)="errors.clear()" aria-label="Meldung schließen">×</button>
      </div>
    }
  `,
  styles: `
    .error-banner {
      display: flex;
      justify-content: space-between;
      align-items: center;
      gap: 1rem;
      margin-bottom: 1.25rem;
      padding: 0.85rem 1rem;
      border: 1px solid #f0b7b7;
      border-left: 4px solid var(--c-danger);
      border-radius: var(--radius);
      background: var(--c-danger-soft);
      color: var(--c-danger);
      font-weight: 500;
      box-shadow: var(--shadow-sm);
    }
    button {
      min-height: 2rem;
      width: 2rem;
      padding: 0;
      border: none;
      background: none;
      font-size: 1.25rem;
      color: inherit;
    }
    button:hover:not(:disabled) {
      background: rgb(198 40 40 / 10%);
    }
  `,
})
export class ErrorBanner {
  protected readonly errors = inject(ErrorService);
}
