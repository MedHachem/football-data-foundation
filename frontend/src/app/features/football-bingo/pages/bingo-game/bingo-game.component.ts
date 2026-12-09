import { ChangeDetectionStrategy, Component, OnInit, effect, inject } from '@angular/core';
import { Router } from '@angular/router';

import { BadgeComponent } from '../../../../shared/components/ui/badge/badge.component';
import { ButtonComponent } from '../../../../shared/components/ui/button/button.component';
import { CardComponent } from '../../../../shared/components/ui/card/card.component';
import { CandidatePlayerCardComponent } from '../../components/candidate-player-card/candidate-player-card.component';
import { BingoGridComponent } from '../../components/bingo-grid/bingo-grid.component';
import { GameScoreComponent } from '../../components/game-score/game-score.component';
import { GameTimerComponent } from '../../components/game-timer/game-timer.component';
import { BingoGameStore } from '../../state/bingo-game.store';

/**
 * Orchestrates one playthrough: wires the grid, candidate-player card, score/timer to the
 * store, and nothing else - all game rules live in the backend and are only ever reflected
 * here, never computed locally (see `BingoGameStore`'s class doc).
 *
 * Player-first flow: the store holds one proposed candidate at a time; tapping any unanswered
 * cell places that exact candidate there via {@link BingoGameStore#placeCandidateOnCell}.
 */
@Component({
  selector: 'app-bingo-game',
  standalone: true,
  imports: [BingoGridComponent, CandidatePlayerCardComponent, GameScoreComponent, GameTimerComponent, ButtonComponent, CardComponent, BadgeComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './bingo-game.component.html',
  styleUrl: './bingo-game.component.scss'
})
export class BingoGameComponent implements OnInit {
  private readonly router = inject(Router);
  protected readonly store = inject(BingoGameStore);

  constructor() {
    effect(() => {
      if (this.store.isFinished()) {
        void this.router.navigate(['/bingo', 'results']);
      }
    });
  }

  ngOnInit(): void {
    void this.initialize();
  }

  private async initialize(): Promise<void> {
    await this.store.loadToday();
    await this.store.loadCandidatePlayer();
  }

  protected onCellChosen(cellId: number): void {
    void this.store.placeCandidateOnCell(cellId);
  }

  protected onSkip(): void {
    void this.store.skipCandidate();
  }

  protected onExpired(): void {
    void this.store.refreshProgress();
  }

  protected goHome(): void {
    void this.router.navigate(['/bingo']);
  }
}
