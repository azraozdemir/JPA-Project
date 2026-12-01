import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { httpResource } from '@angular/common/http';
import { RouterLink } from '@angular/router';
import { disabled, form, FormField, FormRoot, min, required, validate } from '@angular/forms/signals';
import { firstValueFrom } from 'rxjs';
import { ErrorService } from '../../core/error.service';
import { CourseDto, RoomDto, SessionDto, SessionModel, TrainerDto } from './session-planning';
import { SessionPlanningApi } from './session-planning.api';

@Component({
  selector: 'app-session-planning-page',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [FormRoot, FormField, RouterLink],
  templateUrl: './session-planning-page.html',
  styleUrl: './session-planning-page.scss',
})
export class SessionPlanningPage {
  private readonly api = inject(SessionPlanningApi);
  private readonly errors = inject(ErrorService);

  protected readonly created = signal<SessionDto | null>(null);

  // ---- Formularmodell ----------------------------------------------------------
  private readonly emptyModel: SessionModel = {
    courseId: '',
    trainerId: '',
    start: '',
    end: '',
    maxParticipants: 10,
    roomId: '',
  };
  protected readonly model = signal<SessionModel>({ ...this.emptyModel });

  // ---- Lesen mit httpResource ------------------------------------------------
  protected readonly courses = httpResource<CourseDto[]>(() => this.api.coursesUrl, { defaultValue: [] });
  protected readonly courseList = computed(() => {
    if (this.courses.hasValue()) {
      return this.courses.value();
    }
    return [];
  });

  protected readonly trainers = httpResource<TrainerDto[]>(() => this.api.trainersUrl, { defaultValue: [] });
  protected readonly trainerList = computed(() => {
    if (this.trainers.hasValue()) {
      return this.trainers.value();
    }
    return [];
  });

  /** Gültiger Zeitraum für die Raumsuche, sonst null (dann wird nichts geladen). */
  protected readonly period = computed(() => {
    const m = this.model();
    if (m.start === '' || m.end === '' || m.end <= m.start) {
      return null;
    }
    return { start: m.start, end: m.end, minCapacity: Math.max(m.maxParticipants || 0, 0) };
  });

  /** Lädt automatisch neu, sobald sich Zeitraum oder Teilnehmerzahl ändern. */
  protected readonly rooms = httpResource<RoomDto[]>(
    () => {
      const period = this.period();
      if (period === null) {
        return undefined;
      }
      return {
        url: this.api.availableRoomsUrl,
        params: { start: period.start, end: period.end, minCapacity: period.minCapacity },
      };
    },
    { defaultValue: [] },
  );
  protected readonly roomList = computed(() => {
    if (this.rooms.hasValue()) {
      return this.rooms.value();
    }
    return [];
  });

  protected readonly selectedCourse = computed(() => {
    const courseId = this.model().courseId;
    return this.courseList().find((course) => String(course.id) === courseId) ?? null;
  });

  // ---- Formular (Signal Forms) -------------------------------------------------
  protected readonly sessionForm = form(
    this.model,
    (s) => {
      required(s.courseId, { message: 'Bitte einen Kurs auswählen' });
      required(s.trainerId, { message: 'Bitte einen Trainer auswählen' });
      required(s.start, { message: 'Beginn ist ein Pflichtfeld' });
      required(s.end, { message: 'Ende ist ein Pflichtfeld' });
      validate(s.end, ({ value, valueOf }) => {
        const start = valueOf(s.start);
        if (value() === '' || start === '') {
          return null;
        }
        if (value() <= start) {
          return { kind: 'endBeforeStart', message: 'Ende muss nach dem Beginn liegen' };
        }
        return null;
      });
      required(s.maxParticipants, { message: 'Maximale Teilnehmerzahl ist ein Pflichtfeld' });
      min(s.maxParticipants, 1, { message: 'Mindestens 1 Teilnehmer' });
      disabled(s.roomId, { when: () => this.period() === null });
      required(s.roomId, { message: 'Bitte einen freien Raum auswählen' });
      validate(s.roomId, ({ value }) => {
        if (value() === '') {
          return null;
        }
        if (!this.roomList().some((room) => String(room.id) === value())) {
          return { kind: 'roomNotFree', message: 'Dieser Raum ist im gewählten Zeitraum nicht frei' };
        }
        return null;
      });
    },
    {
      submission: {
        action: async () => {
          const m = this.model();
          try {
            const session = await firstValueFrom(
              this.api.create({
                courseId: Number(m.courseId),
                trainerId: Number(m.trainerId),
                roomId: Number(m.roomId),
                startTime: m.start,
                endTime: m.end,
                maxParticipants: m.maxParticipants,
              }),
            );
            this.errors.clear();
            this.created.set(session);
            this.model.set({ ...this.emptyModel });
            this.sessionForm().reset();
          } catch {
            // Konflikt (Trainer belegt, Raum zu klein, …) zeigt der errorInterceptor zentral an
            this.created.set(null);
            this.rooms.reload();
          }
          return undefined;
        },
      },
    },
  );

  /** Ende = Beginn + Kursdauer vorschlagen. */
  protected suggestEnd(): void {
    const course = this.selectedCourse();
    const start = this.model().start;
    if (course === null || start === '') {
      return;
    }
    const end = new Date(start);
    end.setMinutes(end.getMinutes() + course.durationMinutes);
    this.model.update((m) => ({ ...m, end: toLocalDateTime(end) }));
  }
}

function toLocalDateTime(date: Date): string {
  const pad = (n: number) => String(n).padStart(2, '0');
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}T${pad(date.getHours())}:${pad(date.getMinutes())}`;
}
