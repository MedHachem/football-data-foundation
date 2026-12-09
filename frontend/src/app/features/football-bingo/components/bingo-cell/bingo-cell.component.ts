import { ChangeDetectionStrategy, Component, computed, input, output } from '@angular/core';

import { FootballEntityIconComponent } from '../../../../shared/components/ui/football-entity-icon/football-entity-icon.component';
import { BingoCell } from '../../models/bingo.models';

export type BingoCellVisualState = 'idle' | 'correct';

/**
 * One cell of the 4x4 grid. Purely presentational - it derives its own visual state from the
 * cell data it's given (no cell-specific business logic lives here). In the player-first flow,
 * clicking any unanswered cell places the currently-proposed candidate player on it - the
 * parent page decides whether clicks are currently allowed (`disabled`).
 *
 * A cell is never shown as "wrong": the backend only ever reports a correct answer against a
 * cell (an incorrect guess doesn't lock it - see the backend's "invalid vs. incorrect vs.
 * locked" rule), so a cell is either still open (`idle`) or resolved (`correct`).
 */
@Component({
  selector: 'app-bingo-cell',
  standalone: true,
  imports: [FootballEntityIconComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './bingo-cell.component.html',
  styleUrl: './bingo-cell.component.scss'
})
export class BingoCellComponent {
  readonly cell = input.required<BingoCell>();
  readonly disabled = input(false);
  readonly chosen = output<number>();

  protected readonly state = computed<BingoCellVisualState>(() => (this.cell().answered ? 'correct' : 'idle'));

  protected onClick(): void {
    const cell = this.cell();
    if (this.disabled() || cell.answered) {
      return;
    }
    this.chosen.emit(cell.id);
  }
}
