import { BingoCell, BingoChallenge, CandidatePlayer, BingoResult } from '../models/bingo.models';

export function makeCell(overrides: Partial<BingoCell> = {}): BingoCell {
  return {
    id: 1,
    row: 0,
    col: 0,
    category: 'NATIONALITY',
    difficulty: 'EASY',
    points: 10,
    promptText: 'Name a player from Nigeria',
    entityCode: 'NGA',
    entityName: 'Nigeria',
    answered: false,
    correct: null,
    submittedPlayerId: null,
    submittedPlayerName: null,
    ...overrides
  };
}

export function makeChallenge(overrides: Partial<BingoChallenge> = {}): BingoChallenge {
  return {
    challengeId: 1,
    challengeDate: '2026-12-08',
    expiresAt: '2026-12-09T00:00:00Z',
    minVerificationStatus: 'VERIFIED',
    sessionId: 10,
    sessionStatus: 'IN_PROGRESS',
    totalScore: 0,
    answeredCount: 0,
    totalCells: 16,
    cells: Array.from({ length: 16 }, (_, i) =>
      makeCell({ id: i + 1, row: Math.floor(i / 4), col: i % 4 })
    ),
    ...overrides
  };
}

export function makeCandidate(overrides: Partial<CandidatePlayer> = {}): CandidatePlayer {
  return {
    playerId: 55,
    displayName: 'Test Player',
    nationalityIso3: 'NGA',
    nationalityName: 'Nigeria',
    positionCode: 'ST',
    positionName: 'Striker',
    candidatesRemaining: 5,
    ...overrides
  };
}

export function makeResult(overrides: Partial<BingoResult> = {}): BingoResult {
  return {
    sessionId: 10,
    challengeDate: '2026-12-08',
    sessionStatus: 'COMPLETED',
    correctCount: 12,
    totalCells: 16,
    totalScore: 170,
    completedAt: '2026-12-08T10:00:00Z',
    durationSeconds: 300,
    ...overrides
  };
}
