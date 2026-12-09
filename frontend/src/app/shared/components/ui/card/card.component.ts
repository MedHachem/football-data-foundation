import { ChangeDetectionStrategy, Component, input } from '@angular/core';

@Component({
  selector: 'app-card',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="app-card" [class.app-card--pattern]="pattern()">
      <ng-content />
    </div>
  `,
  styleUrl: './card.component.scss'
})
export class CardComponent {
  readonly pattern = input(false);
}
