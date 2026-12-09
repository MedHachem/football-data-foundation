import { Injectable } from '@angular/core';

const STORAGE_KEY = 'football-platform.participantId';

/**
 * This platform has no account system - the backend identifies "who's playing" purely by an
 * opaque, client-generated UUID (see `BingoGameSession.participantId`). This service is the one
 * place that id is created and persisted (`localStorage`, so it survives a page refresh - see the
 * timer/skip audit in the README for why session resumption depends on this), so every game
 * feature reuses the same participant across games rather than minting its own.
 */
@Injectable({ providedIn: 'root' })
export class ParticipantService {
  private readonly id: string;

  constructor() {
    this.id = this.loadOrCreate();
  }

  getParticipantId(): string {
    return this.id;
  }

  private loadOrCreate(): string {
    const existing = localStorage.getItem(STORAGE_KEY);
    if (existing) {
      return existing;
    }
    const created = crypto.randomUUID();
    localStorage.setItem(STORAGE_KEY, created);
    return created;
  }
}
