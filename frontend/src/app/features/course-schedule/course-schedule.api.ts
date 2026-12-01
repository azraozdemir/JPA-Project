import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { API_BASE_URL } from '../../core/api';
import { EnrollmentDto } from './course-schedule';

@Injectable({ providedIn: 'root' })
export class CourseScheduleApi {
  private readonly http = inject(HttpClient);
  private readonly api = inject(API_BASE_URL);

  // ---- URLs für Lesezugriffe mit httpResource ----
  readonly sessionsUrl = `${this.api}/sessions`;
  readonly membersUrl = `${this.api}/members`;

  memberEnrollmentsUrl(memberId: number): string {
    return `${this.api}/members/${memberId}/enrollments`;
  }

  // ---- Schreibzugriffe mit HttpClient ----
  book(sessionId: number, memberId: number): Observable<EnrollmentDto> {
    return this.http.post<EnrollmentDto>(`${this.sessionsUrl}/${sessionId}/enrollments`, { memberId });
  }

  cancel(sessionId: number, memberId: number): Observable<void> {
    return this.http.delete<void>(`${this.sessionsUrl}/${sessionId}/enrollments/${memberId}`);
  }
}
