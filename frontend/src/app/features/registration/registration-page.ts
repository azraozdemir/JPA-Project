import { ChangeDetectionStrategy, Component } from '@angular/core';

/** Registrierung – wird in #26 umgesetzt. */
@Component({
  selector: 'app-registration-page',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <h1>Registrierung</h1>
    <p class="placeholder">Diese Seite wird in #26 umgesetzt.</p>
  `,
})
export class RegistrationPage {}
