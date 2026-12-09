import { ChangeDetectionStrategy, Component, input, output } from '@angular/core';

import { ButtonComponent } from '../../../../shared/components/ui/button/button.component';
import { CandidatePlayer } from '../../models/bingo.models';

/**
 * The player-first flow's centerpiece: shows one candidate player at a time (never which cell
 * they match, nor their nationality/position - both would trivially hint at NATIONALITY/POSITION
 * cells) with a Skip action to see a different candidate. Purely presentational;
 * `BingoGameComponent` owns what "skip" and picking a cell actually do against the store.
 */
@Component({
  selector: 'app-candidate-player-card',
  standalone: true,
  imports: [ButtonComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './candidate-player-card.component.html',
  styleUrl: './candidate-player-card.component.scss'
})
export class CandidatePlayerCardComponent {
  readonly candidate = input<CandidatePlayer | null>(null);
  readonly loading = input(false);
  /** True once the backend has no eligible candidate left for any unanswered cell - a legitimate dead-end state, not a transient error. */
  readonly exhausted = input(false);
  readonly skip = output<void>();
}
