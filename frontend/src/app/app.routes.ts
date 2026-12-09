import { Routes } from '@angular/router';

/**
 * Football Bingo is the only playable game today, so '/' redirects straight to it. The
 * `/bingo` mount point (rather than hosting it at root) is what keeps this ready for
 * Contextinho/Possession Play later: each would get its own top-level path and lazy chunk,
 * and '/' would become a real multi-game hub instead of a redirect.
 */
export const routes: Routes = [
  { path: '', pathMatch: 'full', redirectTo: 'bingo' },
  {
    path: 'bingo',
    loadChildren: () => import('./features/football-bingo/football-bingo.routes').then((m) => m.FOOTBALL_BINGO_ROUTES)
  },
  { path: '**', redirectTo: 'bingo' }
];
