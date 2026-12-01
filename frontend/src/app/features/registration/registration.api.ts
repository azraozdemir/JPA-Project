import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { API_BASE_URL } from '../../core/api';
import { RegistrationRequest, RegistrationResponse } from './registration';

@Injectable({ providedIn: 'root' })
export class RegistrationApi {
  private readonly http = inject(HttpClient);
  private readonly api = inject(API_BASE_URL);

  /** URL für Lesezugriffe mit httpResource (nur aktive Tarife) */
  readonly plansUrl = `${this.api}/plans`;

  register(request: RegistrationRequest): Observable<RegistrationResponse> {
    return this.http.post<RegistrationResponse>(`${this.api}/registrations`, request);
  }
}
