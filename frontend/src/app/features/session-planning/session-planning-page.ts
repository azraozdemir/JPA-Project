import { ChangeDetectionStrategy, Component } from '@angular/core';

/** Kurstermin planen – wird in #28 umgesetzt. */
@Component({
  selector: 'app-session-planning-page',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <h1>Kurstermin planen</h1>
    <p class="placeholder">Diese Seite wird in #28 umgesetzt.</p>
  `,
})
export class SessionPlanningPage {}
