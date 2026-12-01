import { RenderMode, ServerRoute } from '@angular/ssr';

/**
 * Alle Seiten werden im Browser gerendert. Die Seiten laden ihre Daten erst zur Laufzeit
 * vom Backend; beim Vorab-Rendern (Prerender) während `ng build` wäre das Backend nicht erreichbar.
 */
export const serverRoutes: ServerRoute[] = [
  {
    path: '**',
    renderMode: RenderMode.Client,
  },
];
