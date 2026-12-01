import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { httpResource } from '@angular/common/http';
import { firstValueFrom } from 'rxjs';
import { ErrorService } from '../../core/error.service';
import { MemberDto, MemberEnrollmentDto, SessionDto } from './course-schedule';
import { CourseScheduleApi } from './course-schedule.api';

interface Day {
  date: string;
  label: string;
  sessions: SessionDto[];
}

@Component({
  selector: 'app-course-schedule-page',
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './course-schedule-page.html',
  styleUrl: './course-schedule-page.scss',
})
export class CourseSchedulePage {
  private readonly api = inject(CourseScheduleApi);
  private readonly errors = inject(ErrorService);

  // ---- Woche -------------------------------------------------------------------
  protected readonly weekStart = signal(mondayOf(new Date()));
  protected readonly weekEnd = computed(() => addDays(this.weekStart(), 6));
  protected readonly weekLabel = computed(
    () => `${formatDay(this.weekStart())} – ${formatDay(this.weekEnd())}`,
  );

  /** Lädt automatisch neu, sobald die Woche wechselt. */
  protected readonly sessions = httpResource<SessionDto[]>(
    () => ({
      url: this.api.sessionsUrl,
      params: { from: toIsoDate(this.weekStart()), to: toIsoDate(this.weekEnd()) },
    }),
    { defaultValue: [] },
  );

  protected readonly days = computed<Day[]>(() => {
    let sessions: SessionDto[] = [];
    if (this.sessions.hasValue()) {
      sessions = this.sessions.value();
    }
    const result: Day[] = [];
    for (let i = 0; i < 7; i++) {
      const day = addDays(this.weekStart(), i);
      const iso = toIsoDate(day);
      result.push({
        date: iso,
        label: day.toLocaleDateString('de-AT', { weekday: 'long', day: '2-digit', month: '2-digit' }),
        sessions: sessions.filter((s) => s.startTime.startsWith(iso)),
      });
    }
    return result;
  });

  // ---- Mitglied und seine Buchungen ---------------------------------------------
  protected readonly selectedMemberId = signal<number | null>(null);

  protected readonly members = httpResource<MemberDto[]>(() => this.api.membersUrl, { defaultValue: [] });
  protected readonly memberList = computed(() => {
    if (this.members.hasValue()) {
      return this.members.value();
    }
    return [];
  });

  protected readonly enrollments = httpResource<MemberEnrollmentDto[]>(
    () => {
      const memberId = this.selectedMemberId();
      if (memberId === null) {
        return undefined;
      }
      return this.api.memberEnrollmentsUrl(memberId);
    },
    { defaultValue: [] },
  );
  protected readonly bookedSessionIds = computed(() => {
    if (this.enrollments.hasValue()) {
      return new Set(this.enrollments.value().map((e) => e.sessionId));
    }
    return new Set<number>();
  });

  protected readonly busySessionId = signal<number | null>(null);

  // ---- Aktionen -------------------------------------------------------------------
  protected previousWeek(): void {
    this.weekStart.update((start) => addDays(start, -7));
  }

  protected nextWeek(): void {
    this.weekStart.update((start) => addDays(start, 7));
  }

  protected currentWeek(): void {
    this.weekStart.set(mondayOf(new Date()));
  }

  protected selectMember(value: string): void {
    if (value === '') {
      this.selectedMemberId.set(null);
      return;
    }
    this.selectedMemberId.set(Number(value));
  }

  protected isBooked(sessionId: number): boolean {
    return this.bookedSessionIds().has(sessionId);
  }

  protected async book(session: SessionDto): Promise<void> {
    const memberId = this.selectedMemberId();
    if (memberId === null) {
      return;
    }
    await this.write(session.id, () => firstValueFrom(this.api.book(session.id, memberId)));
  }

  protected async cancel(session: SessionDto): Promise<void> {
    const memberId = this.selectedMemberId();
    if (memberId === null) {
      return;
    }
    await this.write(session.id, () => firstValueFrom(this.api.cancel(session.id, memberId)));
  }

  protected time(dateTime: string): string {
    return dateTime.substring(11, 16);
  }

  /** Schreibzugriff ausführen, danach Termine (freie Plätze) und Buchungen neu laden. */
  private async write(sessionId: number, request: () => Promise<unknown>): Promise<void> {
    this.busySessionId.set(sessionId);
    try {
      await request();
      this.errors.clear();
    } catch {
      // z. B. 409 "Termin ist ausgebucht" – zeigt der errorInterceptor zentral an
    } finally {
      this.busySessionId.set(null);
      this.sessions.reload();
      this.enrollments.reload();
    }
  }
}

function mondayOf(date: Date): Date {
  const result = new Date(date.getFullYear(), date.getMonth(), date.getDate());
  const weekday = (result.getDay() + 6) % 7; // Montag = 0
  result.setDate(result.getDate() - weekday);
  return result;
}

function addDays(date: Date, days: number): Date {
  const result = new Date(date);
  result.setDate(result.getDate() + days);
  return result;
}

function toIsoDate(date: Date): string {
  const pad = (n: number) => String(n).padStart(2, '0');
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`;
}

function formatDay(date: Date): string {
  return date.toLocaleDateString('de-AT', { day: '2-digit', month: '2-digit', year: 'numeric' });
}
