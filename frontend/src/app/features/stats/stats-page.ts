import { ChangeDetectionStrategy, Component } from '@angular/core';

/** Statistiken – wird in #30 umgesetzt. */
@Component({
  selector: 'app-stats-page',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <h1>Statistiken</h1>
    <p class="placeholder">Diese Seite wird in #30 umgesetzt.</p>
  `,
})
export class StatsPage {}
