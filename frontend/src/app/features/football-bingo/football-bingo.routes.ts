import { Routes } from '@angular/router';

/** Lazy-loaded from `app.routes.ts` - keeps this feature's bundle (and any future game's) out of the initial chunk. */
export const FOOTBALL_BINGO_ROUTES: Routes = [
  {
    path: '',
    loadComponent: () => import('./pages/bingo-home/bingo-home.component').then((m) => m.BingoHomeComponent)
  },
  {
    path: 'play',
    loadComponent: () => import('./pages/bingo-game/bingo-game.component').then((m) => m.BingoGameComponent)
  },
  {
    path: 'results',
    loadComponent: () => import('./pages/bingo-results/bingo-results.component').then((m) => m.BingoResultsComponent)
  }
];
