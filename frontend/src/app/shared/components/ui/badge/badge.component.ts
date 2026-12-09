import { ChangeDetectionStrategy, Component, input } from '@angular/core';

export type BadgeTone = 'neutral' | 'success' | 'danger' | 'accent';

@Component({
  selector: 'app-badge',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `<span class="app-badge" [class]="'app-badge--' + tone()"><ng-content /></span>`,
  styleUrl: './badge.component.scss'
})
export class BadgeComponent {
  readonly tone = input<BadgeTone>('neutral');
}
