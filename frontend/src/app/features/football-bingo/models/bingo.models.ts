import { VerificationStatus } from '../../../core/models/player.models';

/** Mirrors `BingoCategoryCode`. */
export type BingoCategoryCode = 'CLUB' | 'NATIONALITY' | 'COMPETITION' | 'TROPHY' | 'POSITION';

/** Mirrors `BingoDifficulty`. */
export type BingoDifficulty = 'EASY' | 'MEDIUM' | 'HARD';

/** Mirrors `BingoSessionStatus`. */
export type BingoSessionStatus = 'IN_PROGRESS' | 'COMPLETED' | 'EXPIRED';

/**
 * Mirrors `BingoCellDto`. `entityCode`/`entityName` identify the concrete criterion behind
 * `category` (country ISO3 for NATIONALITY, club/competition id for CLUB/COMPETITION/TROPHY,
 * position code for POSITION) - see the backend javadoc on `BingoCellDto`. Used to look up an
 * icon via `FootballEntityIconComponent`, never parsed out of `promptText`.
 */
export interface BingoCell {
  readonly id: number;
  readonly row: number;
  readonly col: number;
  readonly category: BingoCategoryCode;
  readonly difficulty: BingoDifficulty;
  readonly points: number;
  readonly promptText: string;
  readonly entityCode: string;
  readonly entityName: string;
  readonly answered: boolean;
  readonly correct: boolean | null;
  readonly submittedPlayerId: number | null;
  readonly submittedPlayerName: string | null;
}

/** Mirrors `BingoChallengeDto` - returned by both "today's challenge" and "session progress". */
export interface BingoChallenge {
  readonly challengeId: number;
  readonly challengeDate: string;
  readonly expiresAt: string;
  readonly minVerificationStatus: VerificationStatus;
  readonly sessionId: number | null;
  readonly sessionStatus: BingoSessionStatus | null;
  readonly totalScore: number;
  readonly answeredCount: number;
  readonly totalCells: number;
  readonly cells: readonly BingoCell[];
}

/** Mirrors `SubmitAnswerRequest`. */
export interface SubmitAnswerRequest {
  readonly participantId: string;
  readonly cellId: number;
  readonly playerId: number;
}

/** Mirrors `BingoAnswerResultDto`. */
export interface BingoAnswerResult {
  readonly cellId: number;
  readonly playerId: number;
  readonly correct: boolean;
  readonly pointsAwarded: number;
  readonly sessionStatus: BingoSessionStatus;
  readonly totalScore: number;
  readonly answeredCount: number;
  readonly totalCells: number;
}

/**
 * Mirrors `CandidatePlayerDto` - one randomly-picked player known to satisfy at least one of
 * the session's still-unanswered cells. Deliberately carries no hint about which cell that is
 * (no `cellId`/`category` field) - the participant has to work that out, same as the backend
 * never discloses it.
 */
export interface CandidatePlayer {
  readonly playerId: number;
  readonly displayName: string;
  readonly nationalityIso3: string;
  readonly nationalityName: string;
  readonly positionCode: string | null;
  readonly positionName: string | null;
  readonly candidatesRemaining: number;
}

/** Mirrors `BingoResultDto` - also the shape of each entry in game history. */
export interface BingoResult {
  readonly sessionId: number;
  readonly challengeDate: string;
  /** COMPLETED (every cell answered) or EXPIRED (the daily deadline passed first) - a result only ever exists for a finalized session. */
  readonly sessionStatus: Extract<BingoSessionStatus, 'COMPLETED' | 'EXPIRED'>;
  readonly correctCount: number;
  readonly totalCells: number;
  readonly totalScore: number;
  readonly completedAt: string;
  readonly durationSeconds: number | null;
}
