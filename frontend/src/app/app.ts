import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { NavigationEnd, Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { filter } from 'rxjs';
import { ErrorService } from './core/error.service';
import { ErrorBanner } from './shared/error-banner';

/** Layout: Kopfzeile mit Navigation, zentrale Fehleranzeige und die aktuelle Seite. */
@Component({
  selector: 'app-root',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [RouterOutlet, RouterLink, RouterLinkActive, ErrorBanner],
  templateUrl: './app.html',
  styleUrl: './app.scss',
})
export class App {
  protected readonly navItems = [
    { path: '/kursplan', label: 'Kursplan' },
    { path: '/registrierung', label: 'Registrierung' },
    { path: '/vertrag', label: 'Mein Vertrag' },
    { path: '/kurstermin-planen', label: 'Kurstermin planen' },
    { path: '/statistiken', label: 'Statistiken' },
  ] as const;

  constructor() {
    // Beim Seitenwechsel eine alte Fehlermeldung ausblenden
    const errors = inject(ErrorService);
    inject(Router)
      .events.pipe(
        filter((event) => event instanceof NavigationEnd),
        takeUntilDestroyed(),
      )
      .subscribe(() => errors.clear());
  }
}
