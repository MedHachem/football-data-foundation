import { Injectable, computed, inject, signal } from '@angular/core';
import { firstValueFrom } from 'rxjs';

import { ApiError } from '../../../core/models/api-error.model';
import { ParticipantService } from '../../../core/services/participant.service';
import { BingoAnswerResult, BingoChallenge, CandidatePlayer, BingoResult } from '../models/bingo.models';
import { BingoApiService } from '../services/bingo-api.service';

/**
 * Single source of truth for Bingo UI state, built on Angular signals so every consuming
 * component re-renders predictably from one place rather than juggling its own local state and
 * prop-drilling. This store never computes correctness, eligibility, or score itself - every
 * signal here is either a verbatim copy of the backend's last response, or pure UI-only state.
 *
 * <h2>Player-first flow</h2>
 * The backend proposes one {@link CandidatePlayer} at a time (known to satisfy at least one
 * still-unanswered cell, but never saying which one); the participant picks a cell to place
 * them on. {@link placeCandidateOnCell} submits exactly the same answer the old cell-first flow
 * did - the only thing that changed is which UI gesture triggers it. After every placement
 * (correct or not) a fresh candidate is fetched automatically, since the previous one's "turn"
 * is over either way. "Skip" is just fetching another candidate without submitting anything -
 * there is no backend call for skip itself (see the README's timer/skip audit).
 *
 * `providedIn: 'root'` is a singleton for the lifetime of the page - state does NOT survive a
 * browser refresh (nor should it: the backend is authoritative), but `participantId` does
 * (`ParticipantService`, backed by `localStorage`), so `loadToday()` after a refresh resumes the
 * same session by re-fetching it from the server, not by resurrecting stale client state.
 */
@Injectable({ providedIn: 'root' })
export class BingoGameStore {
  private readonly api = inject(BingoApiService);
  private readonly participant = inject(ParticipantService);

  private readonly challengeSignal = signal<BingoChallenge | null>(null);
  private readonly resultSignal = signal<BingoResult | null>(null);
  private readonly loadingSignal = signal(false);
  private readonly errorSignal = signal<ApiError | null>(null);
  private readonly candidateSignal = signal<CandidatePlayer | null>(null);
  private readonly candidatesExhaustedSignal = signal(false);
  private readonly lastAnswerSignal = signal<BingoAnswerResult | null>(null);
  private readonly recentHistorySignal = signal<readonly BingoResult[] | null>(null);

  readonly challenge = this.challengeSignal.asReadonly();
  readonly result = this.resultSignal.asReadonly();
  readonly loading = this.loadingSignal.asReadonly();
  readonly error = this.errorSignal.asReadonly();
  readonly candidate = this.candidateSignal.asReadonly();
  /** True once the backend has no eligible candidate left for any unanswered cell - a legitimate dead-end state, not a transient error (see README). */
  readonly candidatesExhausted = this.candidatesExhaustedSignal.asReadonly();
  readonly lastAnswer = this.lastAnswerSignal.asReadonly();
  /** `null` = not loaded yet; `[]` = loaded, genuinely no prior games - callers must distinguish these, never show a placeholder for `null`. */
  readonly recentHistory = this.recentHistorySignal.asReadonly();

  readonly cells = computed(() => this.challengeSignal()?.cells ?? []);
  readonly sessionId = computed(() => this.challengeSignal()?.sessionId ?? null);
  readonly sessionStatus = computed(() => this.challengeSignal()?.sessionStatus ?? null);
  readonly isFinished = computed(() => {
    const status = this.sessionStatus();
    return status === 'COMPLETED' || status === 'EXPIRED';
  });

  getParticipantId(): string {
    return this.participant.getParticipantId();
  }

  /**
   * Shows today's puzzle with no session attached - no `bingo_game_session` row is created by
   * this call. Used by the home screen so looking at "today's challenge" never silently starts
   * a game; only {@link loadToday} (called from the game page) does that.
   */
  async previewToday(): Promise<void> {
    await this.run(async () => {
      const challenge = await firstValueFrom(this.api.getToday());
      this.challengeSignal.set(challenge);
    });
  }

  /** Loads today's puzzle AND creates/resumes this participant's session - called when play starts, and after a refresh of the game page. */
  async loadToday(): Promise<void> {
    await this.run(async () => {
      const challenge = await firstValueFrom(this.api.getToday(this.participant.getParticipantId()));
      this.challengeSignal.set(challenge);
    });
  }

  async refreshProgress(): Promise<void> {
    const sessionId = this.sessionId();
    if (sessionId === null) {
      return;
    }
    await this.run(async () => {
      const challenge = await firstValueFrom(this.api.getProgress(sessionId, this.participant.getParticipantId()));
      this.challengeSignal.set(challenge);
    });
  }

  /**
   * Fetches a fresh candidate player. Called on game start, after skip, and after every
   * placement - every call is independent (the server doesn't remember "the current one"), so
   * this always returns a new random pick.
   */
  async loadCandidatePlayer(): Promise<void> {
    const sessionId = this.sessionId();
    if (sessionId === null || this.isFinished()) {
      return;
    }
    this.loadingSignal.set(true);
    this.errorSignal.set(null);
    try {
      const candidate = await firstValueFrom(this.api.getCandidatePlayer(sessionId, this.participant.getParticipantId()));
      this.candidateSignal.set(candidate);
      this.candidatesExhaustedSignal.set(false);
    } catch (caught) {
      const apiError = caught as ApiError;
      if (apiError.status === 404) {
        this.candidateSignal.set(null);
        this.candidatesExhaustedSignal.set(true);
      } else {
        this.errorSignal.set(apiError);
      }
    } finally {
      this.loadingSignal.set(false);
    }
  }

  /** Skip has no server-side effect - it's purely "show me a different candidate" (see README's skip audit). */
  async skipCandidate(): Promise<void> {
    await this.loadCandidatePlayer();
  }

  /**
   * Submits the currently-shown candidate against the chosen cell and re-syncs the whole grid
   * from the server afterwards - the response to the POST already tells us if it was correct,
   * but re-fetching progress is what keeps this store honest: it never assembles "the new state
   * of the grid" by patching the old one itself. A fresh candidate is fetched afterwards
   * (correct or not - either way this candidate's turn is over), unless the grid just finished.
   */
  async placeCandidateOnCell(cellId: number): Promise<BingoAnswerResult | null> {
    const candidate = this.candidateSignal();
    if (!candidate) {
      return null;
    }
    const result = await this.submitAnswer(cellId, candidate.playerId);
    if (result && !this.isFinished()) {
      await this.loadCandidatePlayer();
    }
    return result;
  }

  /**
   * Submits an answer and re-syncs the whole grid from the server afterwards - the response to
   * the POST already tells us if it was correct, but re-fetching progress is what keeps this
   * store honest: it never assembles "the new state of the grid" by patching the old one itself.
   */
  private async submitAnswer(cellId: number, playerId: number): Promise<BingoAnswerResult | null> {
    const sessionId = this.sessionId();
    if (sessionId === null) {
      return null;
    }
    this.errorSignal.set(null);
    this.loadingSignal.set(true);
    try {
      const result = await firstValueFrom(
        this.api.submitAnswer(sessionId, {
          participantId: this.participant.getParticipantId(),
          cellId,
          playerId
        })
      );
      this.lastAnswerSignal.set(result);
      await this.refreshProgress();
      return result;
    } catch (caught) {
      this.errorSignal.set(caught as ApiError);
      return null;
    } finally {
      this.loadingSignal.set(false);
    }
  }

  async loadResult(): Promise<void> {
    const sessionId = this.sessionId();
    if (sessionId === null) {
      return;
    }
    await this.run(async () => {
      const result = await firstValueFrom(this.api.getResult(sessionId, this.participant.getParticipantId()));
      this.resultSignal.set(result);
    });
  }

  /** Most recent finished games, newest first - used for the home screen's "previous game" card. */
  async loadRecentHistory(count = 3): Promise<void> {
    await this.run(async () => {
      const page = await firstValueFrom(this.api.getHistory(this.participant.getParticipantId(), 0, count));
      this.recentHistorySignal.set(page.content);
    });
  }

  /** Clears in-memory state so the next `loadToday()` starts from a clean slate (used by "play again"). */
  reset(): void {
    this.challengeSignal.set(null);
    this.resultSignal.set(null);
    this.errorSignal.set(null);
    this.candidateSignal.set(null);
    this.candidatesExhaustedSignal.set(false);
    this.lastAnswerSignal.set(null);
  }

  private async run(action: () => Promise<void>): Promise<void> {
    this.loadingSignal.set(true);
    this.errorSignal.set(null);
    try {
      await action();
    } catch (caught) {
      this.errorSignal.set(caught as ApiError);
    } finally {
      this.loadingSignal.set(false);
    }
  }
}
