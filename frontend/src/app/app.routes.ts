import { Routes } from '@angular/router';

/** Ein Eintrag pro Seite; die Seiten liegen unter features/<bereich>/ und werden lazy geladen. */
export const routes: Routes = [
  { path: '', pathMatch: 'full', redirectTo: 'kursplan' },
  {
    path: 'kursplan',
    title: 'Kursplan',
    loadComponent: () =>
      import('./features/course-schedule/course-schedule-page').then((m) => m.CourseSchedulePage),
  },
  {
    path: 'registrierung',
    title: 'Registrierung',
    loadComponent: () =>
      import('./features/registration/registration-page').then((m) => m.RegistrationPage),
  },
  {
    path: 'vertrag',
    title: 'Mein Vertrag',
    loadComponent: () => import('./features/contract/contract-page').then((m) => m.ContractPage),
  },
  {
    path: 'kurstermin-planen',
    title: 'Kurstermin planen',
    loadComponent: () =>
      import('./features/session-planning/session-planning-page').then(
        (m) => m.SessionPlanningPage,
      ),
  },
  {
    path: 'statistiken',
    title: 'Statistiken',
    loadComponent: () => import('./features/stats/stats-page').then((m) => m.StatsPage),
  },
  {
    // Vorlage für das Team (nicht im Menü)
    path: 'vorlage',
    title: 'Vorlage',
    loadComponent: () => import('./features/example/example-page').then((m) => m.ExamplePage),
  },
  { path: '**', redirectTo: 'kursplan' },
];
