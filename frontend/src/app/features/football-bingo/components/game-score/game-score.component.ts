import { ChangeDetectionStrategy, Component, input } from '@angular/core';

@Component({
  selector: 'app-game-score',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="score">
      <span class="score__value">{{ score() }}</span>
      <span class="score__label">points</span>
    </div>
  `,
  styleUrl: './game-score.component.scss'
})
export class GameScoreComponent {
  readonly score = input.required<number>();
}
