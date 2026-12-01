import { ChangeDetectionStrategy, Component } from '@angular/core';

/** Kursplan – wird in #29 umgesetzt. */
@Component({
  selector: 'app-course-schedule-page',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <h1>Kursplan</h1>
    <p class="placeholder">Diese Seite wird in #29 umgesetzt.</p>
  `,
})
export class CourseSchedulePage {}
