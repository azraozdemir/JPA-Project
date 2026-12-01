import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { API_BASE_URL } from '../../core/api';
import { CreateSessionDto, SessionDto } from './session-planning';

@Injectable({ providedIn: 'root' })
export class SessionPlanningApi {
  private readonly http = inject(HttpClient);
  private readonly api = inject(API_BASE_URL);

  // ---- URLs für Lesezugriffe mit httpResource ----
  readonly coursesUrl = `${this.api}/courses`;
  readonly trainersUrl = `${this.api}/trainers`;
  readonly availableRoomsUrl = `${this.api}/rooms/available`;

  create(session: CreateSessionDto): Observable<SessionDto> {
    return this.http.post<SessionDto>(`${this.api}/sessions`, session);
  }
}
