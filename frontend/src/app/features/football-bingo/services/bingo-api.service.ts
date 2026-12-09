import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

import { environment } from '../../../../environments/environment';
import { PageResponse } from '../../../core/models/page-response.model';
import { BingoAnswerResult, BingoChallenge, BingoResult, CandidatePlayer, SubmitAnswerRequest } from '../models/bingo.models';

/**
 * The only place an HTTP call to `/api/v1/bingo/**` is made. Every Bingo component/store talks
 * to the backend exclusively through this service - no component builds its own URL or calls
 * `HttpClient` directly, so there is exactly one place to change if an endpoint's shape changes.
 * No caching/state is kept here - this is a pure request layer; state lives in `BingoGameStore`.
 */
@Injectable({ providedIn: 'root' })
export class BingoApiService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiBaseUrl}/bingo`;

  /**
   * Today's challenge. Pass `participantId` to also create/resume that participant's session -
   * omit it to preview the puzzle with no session attached (the home screen's "daily challenge"
   * summary does this).
   */
  getToday(participantId?: string): Observable<BingoChallenge> {
    let params = new HttpParams();
    if (participantId) {
      params = params.set('participantId', participantId);
    }
    return this.http.get<BingoChallenge>(`${this.baseUrl}/today`, { params });
  }

  submitAnswer(sessionId: number, request: SubmitAnswerRequest): Observable<BingoAnswerResult> {
    return this.http.post<BingoAnswerResult>(`${this.baseUrl}/sessions/${sessionId}/answers`, request);
  }

  /** A random player known to satisfy at least one still-unanswered cell - see `CandidatePlayer`'s doc. */
  getCandidatePlayer(sessionId: number, participantId: string): Observable<CandidatePlayer> {
    const params = new HttpParams().set('participantId', participantId);
    return this.http.get<CandidatePlayer>(`${this.baseUrl}/sessions/${sessionId}/candidate-player`, { params });
  }

  getProgress(sessionId: number, participantId: string): Observable<BingoChallenge> {
    const params = new HttpParams().set('participantId', participantId);
    return this.http.get<BingoChallenge>(`${this.baseUrl}/sessions/${sessionId}/progress`, { params });
  }

  getResult(sessionId: number, participantId: string): Observable<BingoResult> {
    const params = new HttpParams().set('participantId', participantId);
    return this.http.get<BingoResult>(`${this.baseUrl}/sessions/${sessionId}/result`, { params });
  }

  getHistory(participantId: string, page = 0, size = 10): Observable<PageResponse<BingoResult>> {
    const params = new HttpParams().set('participantId', participantId).set('page', page).set('size', size);
    return this.http.get<PageResponse<BingoResult>>(`${this.baseUrl}/history`, { params });
  }
}
