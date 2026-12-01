import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { CurrencyPipe, DecimalPipe } from '@angular/common';
import { httpResource } from '@angular/common/http';
import { form, FormField, min, required, validate } from '@angular/forms/signals';
import { CourseUtilizationDto, OpenPaymentDto, RevenuePerPlanDto } from './stats';
import { StatsApi } from './stats.api';

@Component({
  selector: 'app-stats-page',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [FormField, CurrencyPipe, DecimalPipe],
  templateUrl: './stats-page.html',
  styleUrl: './stats-page.scss',
})
export class StatsPage {
  private readonly api = inject(StatsApi);

  // ---- Kursauslastung ----------------------------------------------------------
  protected readonly utilizationModel = signal({ min: 0 });
  protected readonly utilizationFilter = form(this.utilizationModel, (f) => {
    required(f.min, { message: 'Bitte eine Zahl eingeben' });
    min(f.min, 0, { message: 'Darf nicht negativ sein' });
  });

  /** Lädt automatisch neu, wenn sich der Filter ändert (nur bei gültigem Wert). */
  protected readonly utilization = httpResource<CourseUtilizationDto[]>(
    () => {
      if (!this.utilizationFilter.min().valid()) {
        return undefined;
      }
      return {
        url: this.api.courseUtilizationUrl,
        params: { min: Math.floor(this.utilizationModel().min) },
      };
    },
    { defaultValue: [] },
  );
  protected readonly utilizationRows = computed(() => {
    if (this.utilization.hasValue()) {
      return this.utilization.value();
    }
    return [];
  });

  // ---- Umsatz pro Tarif --------------------------------------------------------
  protected readonly revenueModel = signal({ from: '', to: '' });
  protected readonly revenueFilter = form(this.revenueModel, (f) => {
    validate(f.to, ({ value, valueOf }) => {
      const from = valueOf(f.from);
      if (value() === '' || from === '') {
        return null;
      }
      if (value() < from) {
        return { kind: 'toBeforeFrom', message: '„Bis“ darf nicht vor „Von“ liegen' };
      }
      return null;
    });
  });

  protected readonly revenue = httpResource<RevenuePerPlanDto[]>(
    () => {
      if (!this.revenueFilter().valid()) {
        return undefined;
      }
      const params: Record<string, string> = {};
      const filter = this.revenueModel();
      if (filter.from !== '') {
        params['from'] = filter.from;
      }
      if (filter.to !== '') {
        params['to'] = filter.to;
      }
      return { url: this.api.revenuePerPlanUrl, params };
    },
    { defaultValue: [] },
  );
  protected readonly revenueRows = computed(() => {
    if (this.revenue.hasValue()) {
      return this.revenue.value();
    }
    return [];
  });
  protected readonly revenueTotal = computed(() =>
    this.revenueRows().reduce((sum, row) => sum + Number(row.revenue), 0),
  );

  // ---- Offene Forderungen ------------------------------------------------------
  protected readonly openModel = signal({ month: currentMonth() });
  protected readonly openFilter = form(this.openModel, (f) => {
    required(f.month, { message: 'Bitte einen Abrechnungsmonat wählen' });
  });

  protected readonly openPayments = httpResource<OpenPaymentDto[]>(
    () => {
      const month = this.openModel().month;
      if (!/^\d{4}-\d{2}$/.test(month)) {
        return undefined;
      }
      const [year, monthValue] = month.split('-');
      return {
        url: this.api.openPaymentsUrl,
        params: { year: Number(year), month: Number(monthValue) },
      };
    },
    { defaultValue: [] },
  );
  protected readonly openRows = computed(() => {
    if (this.openPayments.hasValue()) {
      return this.openPayments.value();
    }
    return [];
  });
  protected readonly openTotal = computed(() =>
    this.openRows().reduce((sum, row) => sum + Number(row.openAmount), 0),
  );

  protected statusLabel(row: OpenPaymentDto): string {
    if (row.status === 'UEBERFAELLIG') {
      return 'überfällig';
    }
    return 'offen';
  }

  protected formatDateTime(value: string): string {
    return value.substring(0, 16).replace('T', ' ');
  }
}

function currentMonth(): string {
  const now = new Date();
  return `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}`;
}
