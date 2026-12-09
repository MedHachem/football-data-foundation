import { ChangeDetectionStrategy, Component, input, output } from '@angular/core';

import { BingoCell } from '../../models/bingo.models';
import { BingoCellComponent } from '../bingo-cell/bingo-cell.component';

@Component({
  selector: 'app-bingo-grid',
  standalone: true,
  imports: [BingoCellComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="grid">
      @for (cell of cells(); track cell.id) {
        <app-bingo-cell [cell]="cell" [disabled]="disabled()" (chosen)="cellChosen.emit($event)" />
      }
    </div>
  `,
  styleUrl: './bingo-grid.component.scss'
})
export class BingoGridComponent {
  readonly cells = input.required<readonly BingoCell[]>();
  readonly disabled = input(false);
  readonly cellChosen = output<number>();
}
