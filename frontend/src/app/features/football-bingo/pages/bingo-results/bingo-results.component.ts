import { ChangeDetectionStrategy, Component, OnInit, computed, inject } from '@angular/core';
import { Router } from '@angular/router';

import { BadgeComponent } from '../../../../shared/components/ui/badge/badge.component';
import { ButtonComponent } from '../../../../shared/components/ui/button/button.component';
import { CardComponent } from '../../../../shared/components/ui/card/card.component';
import { BingoGameStore } from '../../state/bingo-game.store';

/**
 * Shows the result of the session currently held in the store - it never fetches an arbitrary
 * past session by id (no such endpoint exists) and never shows a leaderboard (no such endpoint
 * exists either, see the backend's `idx_bingo_result_challenge_score` comment: the index is
 * ready for one, nothing serves it yet).
 */
@Component({
  selector: 'app-bingo-results',
  standalone: true,
  imports: [ButtonComponent, CardComponent, BadgeComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './bingo-results.component.html',
  styleUrl: './bingo-results.component.scss'
})
export class BingoResultsComponent implements OnInit {
  private readonly router = inject(Router);
  protected readonly store = inject(BingoGameStore);

  protected readonly hasActiveSession = computed(() => this.store.sessionId() !== null);

  ngOnInit(): void {
    if (this.store.sessionId() !== null && !this.store.result()) {
      void this.store.loadResult();
    }
  }

  protected viewBoard(): void {
    void this.router.navigate(['/bingo', 'play']);
  }

  protected goHome(): void {
    void this.router.navigate(['/bingo']);
  }
}
