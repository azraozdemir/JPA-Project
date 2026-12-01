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
      margin-bottom: 1rem;
      padding: 0.75rem 1rem;
      border: 1px solid #e5a3a3;
      border-radius: 6px;
      background: #fdecec;
      color: #8a1f1f;
    }
    button {
      border: none;
      background: none;
      font-size: 1.25rem;
      cursor: pointer;
      color: inherit;
    }
  `,
})
export class ErrorBanner {
  protected readonly errors = inject(ErrorService);
}
