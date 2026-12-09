import { TestBed } from '@angular/core/testing';
import { of, throwError } from 'rxjs';

import { ApiError } from '../../../core/models/api-error.model';
import { ParticipantService } from '../../../core/services/participant.service';
import { BingoApiService } from '../services/bingo-api.service';
import { makeCandidate, makeChallenge, makeResult } from '../testing/bingo-fixtures';
import { BingoGameStore } from './bingo-game.store';

describe('BingoGameStore', () => {
  let api: jasmine.SpyObj<BingoApiService>;
  let store: BingoGameStore;

  beforeEach(() => {
    api = jasmine.createSpyObj<BingoApiService>('BingoApiService', [
      'getToday',
      'getCandidatePlayer',
      'submitAnswer',
      'getProgress',
      'getResult',
      'getHistory'
    ]);

    TestBed.configureTestingModule({
      providers: [
        BingoGameStore,
        { provide: BingoApiService, useValue: api },
        { provide: ParticipantService, useValue: { getParticipantId: () => 'participant-1' } }
      ]
    });

    store = TestBed.inject(BingoGameStore);
  });

  it('loadToday populates the challenge and session from the server response', async () => {
    const challenge = makeChallenge();
    api.getToday.and.returnValue(of(challenge));

    await store.loadToday();

    expect(api.getToday).toHaveBeenCalledWith('participant-1');
    expect(store.challenge()).toEqual(challenge);
    expect(store.sessionId()).toBe(10);
    expect(store.loading()).toBeFalse();
    expect(store.error()).toBeNull();
  });

  it('previewToday does not pass a participantId (no session is created)', async () => {
    api.getToday.and.returnValue(of(makeChallenge({ sessionId: null, sessionStatus: null })));

    await store.previewToday();

    expect(api.getToday).toHaveBeenCalledWith();
    expect(store.sessionId()).toBeNull();
  });

  it('loadCandidatePlayer fetches and stores a candidate for the current session', async () => {
    api.getToday.and.returnValue(of(makeChallenge()));
    await store.loadToday();
    const candidate = makeCandidate();
    api.getCandidatePlayer.and.returnValue(of(candidate));

    await store.loadCandidatePlayer();

    expect(api.getCandidatePlayer).toHaveBeenCalledWith(10, 'participant-1');
    expect(store.candidate()).toEqual(candidate);
    expect(store.candidatesExhausted()).toBeFalse();
  });

  it('loadCandidatePlayer treats a 404 as "candidates exhausted", not a hard error', async () => {
    api.getToday.and.returnValue(of(makeChallenge()));
    await store.loadToday();
    const notFound: ApiError = { status: 404, message: 'No eligible candidate players remain', fieldErrors: [], isConflict: false };
    api.getCandidatePlayer.and.returnValue(throwError(() => notFound));

    await store.loadCandidatePlayer();

    expect(store.candidate()).toBeNull();
    expect(store.candidatesExhausted()).toBeTrue();
    expect(store.error()).toBeNull();
  });

  it('loadCandidatePlayer surfaces a genuine error (not 404) through the normal error signal', async () => {
    api.getToday.and.returnValue(of(makeChallenge()));
    await store.loadToday();
    const serverError: ApiError = { status: 500, message: 'boom', fieldErrors: [], isConflict: false };
    api.getCandidatePlayer.and.returnValue(throwError(() => serverError));

    await store.loadCandidatePlayer();

    expect(store.candidatesExhausted()).toBeFalse();
    expect(store.error()).toEqual(serverError);
  });

  it('skipCandidate just fetches a new candidate - no answer is submitted', async () => {
    api.getToday.and.returnValue(of(makeChallenge()));
    await store.loadToday();
    api.getCandidatePlayer.and.returnValue(of(makeCandidate({ playerId: 99 })));

    await store.skipCandidate();

    expect(api.getCandidatePlayer).toHaveBeenCalled();
    expect(api.submitAnswer).not.toHaveBeenCalled();
    expect(store.candidate()?.playerId).toBe(99);
  });

  it('placing the current candidate on a cell submits it, re-syncs progress, and fetches the next candidate', async () => {
    const initial = makeChallenge();
    api.getToday.and.returnValue(of(initial));
    await store.loadToday();
    api.getCandidatePlayer.and.returnValue(of(makeCandidate({ playerId: 55 })));
    await store.loadCandidatePlayer();

    api.submitAnswer.and.returnValue(
      of({
        cellId: 1,
        playerId: 55,
        correct: true,
        pointsAwarded: 10,
        sessionStatus: 'IN_PROGRESS',
        totalScore: 10,
        answeredCount: 1,
        totalCells: 16
      })
    );
    const refreshed = makeChallenge({
      totalScore: 10,
      answeredCount: 1,
      cells: initial.cells.map((cell) =>
        cell.id === 1 ? { ...cell, answered: true, correct: true, submittedPlayerId: 55, submittedPlayerName: 'Test Player' } : cell
      )
    });
    api.getProgress.and.returnValue(of(refreshed));
    const nextCandidate = makeCandidate({ playerId: 77 });
    api.getCandidatePlayer.and.returnValue(of(nextCandidate));

    const result = await store.placeCandidateOnCell(1);

    expect(result?.correct).toBeTrue();
    expect(api.submitAnswer).toHaveBeenCalledWith(10, { participantId: 'participant-1', cellId: 1, playerId: 55 });
    expect(store.challenge()?.totalScore).toBe(10);
    expect(store.cells().find((c) => c.id === 1)?.answered).toBeTrue();
    expect(store.candidate()).toEqual(nextCandidate);
  });

  it('a rejected placement (409 conflict) sets the error and does not consume the slot or fetch a new candidate', async () => {
    api.getToday.and.returnValue(of(makeChallenge()));
    await store.loadToday();
    api.getCandidatePlayer.and.returnValue(of(makeCandidate({ playerId: 55 })));
    await store.loadCandidatePlayer();

    const conflict: ApiError = { status: 409, message: "Player does not meet this challenge's verification policy", fieldErrors: [], isConflict: true };
    api.submitAnswer.and.returnValue(throwError(() => conflict));

    const result = await store.placeCandidateOnCell(1);

    expect(result).toBeNull();
    expect(store.error()).toEqual(conflict);
    expect(api.getProgress).not.toHaveBeenCalled();
    expect(store.cells().find((c) => c.id === 1)?.answered).toBeFalse();
    // The same candidate is still shown - no new one was fetched after a failed placement.
    expect(api.getCandidatePlayer).toHaveBeenCalledTimes(1);
  });

  it('placeCandidateOnCell is a no-op when there is no candidate currently shown', async () => {
    api.getToday.and.returnValue(of(makeChallenge()));
    await store.loadToday();

    const result = await store.placeCandidateOnCell(1);

    expect(result).toBeNull();
    expect(api.submitAnswer).not.toHaveBeenCalled();
  });

  it('loadResult does nothing when there is no active session', async () => {
    await store.loadResult();

    expect(api.getResult).not.toHaveBeenCalled();
    expect(store.result()).toBeNull();
  });

  it('loadResult fetches and stores the result for the current session', async () => {
    api.getToday.and.returnValue(of(makeChallenge()));
    await store.loadToday();
    api.getResult.and.returnValue(of(makeResult()));

    await store.loadResult();

    expect(api.getResult).toHaveBeenCalledWith(10, 'participant-1');
    expect(store.result()?.totalScore).toBe(170);
  });

  it('reset clears all in-memory state, including the current candidate', async () => {
    api.getToday.and.returnValue(of(makeChallenge()));
    await store.loadToday();
    api.getCandidatePlayer.and.returnValue(of(makeCandidate()));
    await store.loadCandidatePlayer();

    store.reset();

    expect(store.challenge()).toBeNull();
    expect(store.result()).toBeNull();
    expect(store.candidate()).toBeNull();
    expect(store.candidatesExhausted()).toBeFalse();
  });
});
