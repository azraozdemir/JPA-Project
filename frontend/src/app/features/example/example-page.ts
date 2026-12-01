import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { httpResource } from '@angular/common/http';
import { form, FormField, FormRoot, min, required } from '@angular/forms/signals';
import { firstValueFrom } from 'rxjs';
import { CreateRoomDto, RoomDto } from './room';
import { RoomApi } from './room.api';

/**
 * VORLAGE für alle Seiten (#5) – zeigt das Zusammenspiel gegen GET/POST /api/rooms (#3):
 *  - Lesen:      httpResource (lädt automatisch, Zustand als Signals: value, isLoading, error)
 *  - Schreiben:  HttpClient über einen Service (RoomApi.create)
 *  - Formular:   Signal Forms (form, [formRoot], [formField], Validierung mit required/min)
 *  - Zustand:    signal und computed
 *  - Fehler:     werden zentral vom errorInterceptor angezeigt, die Seite muss nichts tun
 *
 * Erreichbar unter /vorlage (nicht im Menü).
 */
@Component({
  selector: 'app-example-page',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [FormRoot, FormField],
  templateUrl: './example-page.html',
  styleUrl: './example-page.scss',
})
export class ExamplePage {
  private readonly roomApi = inject(RoomApi);

  // ---- Lesen mit httpResource ------------------------------------------------
  protected readonly rooms = httpResource<RoomDto[]>(() => this.roomApi.roomsUrl, {
    defaultValue: [],
  });
  // Achtung: Im Fehlerzustand wirft rooms.value() eine Exception → immer über hasValue() absichern
  protected readonly roomList = computed(() => (this.rooms.hasValue() ? this.rooms.value() : []));
  protected readonly totalCapacity = computed(() =>
    this.roomList().reduce((sum, room) => sum + room.capacity, 0),
  );

  // ---- Schreiben mit HttpClient + Signal Forms --------------------------------
  private readonly emptyRoom: CreateRoomDto = { name: '', capacity: 10 };
  protected readonly model = signal<CreateRoomDto>({ ...this.emptyRoom });
  protected readonly lastCreated = signal<RoomDto | null>(null);

  protected readonly roomForm = form(
    this.model,
    (room) => {
      required(room.name, { message: 'Name ist ein Pflichtfeld' });
      required(room.capacity, { message: 'Kapazität ist ein Pflichtfeld' });
      min(room.capacity, 1, { message: 'Kapazität muss mindestens 1 sein' });
    },
    {
      submission: {
        action: async () => {
          try {
            const created = await firstValueFrom(this.roomApi.create(this.model()));
            this.lastCreated.set(created);
            this.model.set({ ...this.emptyRoom });
            this.roomForm().reset();
            this.rooms.reload(); // Liste neu laden
          } catch {
            // Fehlermeldung zeigt der errorInterceptor bereits zentral an
            this.lastCreated.set(null);
          }
          return undefined;
        },
      },
    },
  );
}
