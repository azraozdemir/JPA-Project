import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { API_BASE_URL } from '../../core/api';
import { CreateRoomDto, RoomDto } from './room';

/**
 * VORLAGE Schreibzugriff: POST/PUT/DELETE laufen über HttpClient in einem Service pro Bereich.
 * Die URL wird immer aus API_BASE_URL gebaut.
 * (Lesezugriffe macht die Komponente mit httpResource, siehe ExamplePage.)
 */
@Injectable({ providedIn: 'root' })
export class RoomApi {
  private readonly http = inject(HttpClient);
  private readonly api = inject(API_BASE_URL);

  /** URL für Lesezugriffe mit httpResource */
  readonly roomsUrl = `${this.api}/rooms`;

  create(room: CreateRoomDto): Observable<RoomDto> {
    return this.http.post<RoomDto>(this.roomsUrl, room);
  }
}
