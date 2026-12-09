import { ChangeDetectionStrategy, Component, DestroyRef, computed, effect, inject, input, output, signal } from '@angular/core';

/**
 * A pure countdown DISPLAY to `expiresAt` - the backend is what actually enforces the deadline
 * (`BingoAnswerService.expireIfPastDeadline`, re-checked on every request), so this component
 * never flips anything to "expired" on its own. When the local clock reaches zero it emits
 * `expired` exactly once; the parent reacts by re-fetching progress from the server, which is
 * the only place "is this session actually over" is decided - see the README's timer/skip audit
 * for why there is no separate per-cell timer, only this one daily-challenge deadline.
 *
 * The ring shows the real proportion of the daily window (midnight UTC on `challengeDate` to
 * `expiresAt`) remaining - not a fake fast-draining per-question countdown like a typical
 * quiz-timer widget, since no such thing is enforced server-side for an individual guess.
 */
@Component({
  selector: 'app-game-timer',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './game-timer.component.html',
  styleUrl: './game-timer.component.scss'
})
export class GameTimerComponent {
  readonly expiresAt = input.required<string>();
  readonly challengeDate = input.required<string>();
  readonly expired = output<void>();

  private readonly now = signal(Date.now());
  private hasEmittedExpired = false;

  protected readonly remainingMs = computed(() => new Date(this.expiresAt()).getTime() - this.now());
  protected readonly isUrgent = computed(() => this.remainingMs() < 60 * 60 * 1000);
  protected readonly displayText = computed(() => formatRemaining(this.remainingMs()));
  protected readonly ringLabel = computed(() => formatRingLabel(this.remainingMs()));

  protected readonly percentRemaining = computed(() => {
    const startMs = Date.parse(`${this.challengeDate()}T00:00:00Z`);
    const totalMs = new Date(this.expiresAt()).getTime() - startMs;
    if (totalMs <= 0) {
      return 0;
    }
    return Math.max(0, Math.min(100, (this.remainingMs() / totalMs) * 100));
  });

  protected readonly ringGradient = computed(() => {
    const color = this.isUrgent() ? 'var(--color-warn)' : 'var(--color-success)';
    const percent = this.percentRemaining();
    return `conic-gradient(${color} 0 ${percent}%, var(--color-border) ${percent}% 100%)`;
  });

  constructor() {
    const intervalId = setInterval(() => this.now.set(Date.now()), 1000);
    inject(DestroyRef).onDestroy(() => clearInterval(intervalId));

    effect(() => {
      if (this.remainingMs() <= 0 && !this.hasEmittedExpired) {
        this.hasEmittedExpired = true;
        this.expired.emit();
      }
    });
  }
}

function formatRemaining(ms: number): string {
  if (ms <= 0) {
    return "Time's up";
  }
  const totalSeconds = Math.floor(ms / 1000);
  const hours = Math.floor(totalSeconds / 3600);
  const minutes = Math.floor((totalSeconds % 3600) / 60);
  const seconds = totalSeconds % 60;
  if (hours > 0) {
    return `${hours}h ${minutes}m left`;
  }
  if (minutes > 0) {
    return `${minutes}m ${seconds}s left`;
  }
  return `${seconds}s left`;
}

function formatRingLabel(ms: number): string {
  if (ms <= 0) {
    return '0';
  }
  const totalSeconds = Math.floor(ms / 1000);
  const hours = Math.floor(totalSeconds / 3600);
  if (hours > 0) {
    return `${hours}h`;
  }
  const minutes = Math.floor((totalSeconds % 3600) / 60);
  if (minutes > 0) {
    return `${minutes}m`;
  }
  return `${totalSeconds}s`;
}
