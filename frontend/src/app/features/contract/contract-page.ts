import { ChangeDetectionStrategy, Component } from '@angular/core';

/** Mein Vertrag – wird in #27 umgesetzt. */
@Component({
  selector: 'app-contract-page',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <h1>Mein Vertrag</h1>
    <p class="placeholder">Diese Seite wird in #27 umgesetzt.</p>
  `,
})
export class ContractPage {}
