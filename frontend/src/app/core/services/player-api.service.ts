import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

import { environment } from '../../../environments/environment';
import { PlayerAutocompleteResult } from '../models/player.models';

/**
 * Thin wrapper over the existing, game-agnostic `/players` read API (unrelated to Bingo - this
 * lives in `core`, not `features/football-bingo`, so Contextinho/Possession Play can reuse it
 * without depending on the Bingo feature module).
 */
@Injectable({ providedIn: 'root' })
export class PlayerApiService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiBaseUrl}/players`;

  autocomplete(prefix: string, limit = 10): Observable<readonly PlayerAutocompleteResult[]> {
    const params = new HttpParams().set('prefix', prefix).set('limit', limit);
    return this.http.get<readonly PlayerAutocompleteResult[]>(`${this.baseUrl}/autocomplete`, { params });
  }
}
