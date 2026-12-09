import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';

import { iso2FromIso3 } from '../../../data/country-iso-map';
import { hueFromCode, initialsFromName } from '../../../utils/badge.util';

/**
 * Everything Football Bingo's `BingoCategoryCode` covers, plus `FEDERATION` - not emitted by
 * Bingo today (no cell category for it), but part of the icon system's required scope per the
 * design brief, and free to support now since it's the same fallback-badge code path as CLUB.
 */
export type FootballEntityCategory = 'CLUB' | 'NATIONALITY' | 'COMPETITION' | 'TROPHY' | 'POSITION' | 'FEDERATION';

export type FootballEntityIconSize = 'sm' | 'md' | 'lg';

/**
 * Centralized rendering for "what does this football entity look like" across every feature.
 * Real licensed crests/trophies are intentionally NOT faked here - see README "Asset strategy".
 * Only `NATIONALITY` renders a real asset (an ISO flag, via the `flag-icons` library); every
 * other category renders a deterministic generated badge (initials + a color derived from the
 * entity's own stable code, so the same entity always looks the same without a lookup table).
 * Swapping in real crests/trophies later only touches this component, not its callers.
 */
@Component({
  selector: 'app-football-entity-icon',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="fei" [class]="'fei--' + size()" [attr.title]="entityName()" [attr.aria-label]="entityName()">
      @if (category() === 'NATIONALITY' && iso2(); as code) {
        <img class="fei__flag" [src]="'football/nations/' + code + '.svg'" alt="" />
      } @else if (category() === 'TROPHY') {
        <span class="fei__trophy" [style.background]="fallbackColor()">
          <svg viewBox="0 0 24 24" fill="none" xmlns="http://www.w3.org/2000/svg" aria-hidden="true">
            <path
              d="M7 3h10v3a5 5 0 0 1-5 5 5 5 0 0 1-5-5V3Z"
              stroke="currentColor"
              stroke-width="1.6"
              stroke-linejoin="round"
            />
            <path d="M7 4H3v2a4 4 0 0 0 4 4" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" />
            <path d="M17 4h4v2a4 4 0 0 1-4 4" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" />
            <path d="M12 11v4m-3 3h6m-5 0v-3h4v3" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" />
          </svg>
        </span>
      } @else if (category() === 'POSITION') {
        <span class="fei__position">{{ entityCode() }}</span>
      } @else {
        <span class="fei__fallback" [style.background]="fallbackColor()">{{ initials() }}</span>
      }
    </div>
  `,
  styleUrl: './football-entity-icon.component.scss'
})
export class FootballEntityIconComponent {
  readonly category = input.required<FootballEntityCategory>();
  readonly entityCode = input.required<string>();
  readonly entityName = input.required<string>();
  readonly size = input<FootballEntityIconSize>('md');

  protected readonly iso2 = computed(() => iso2FromIso3(this.entityCode()));
  protected readonly initials = computed(() => initialsFromName(this.entityName()));
  protected readonly fallbackColor = computed(() => `hsl(${hueFromCode(this.entityCode())}, 55%, 42%)`);
}
