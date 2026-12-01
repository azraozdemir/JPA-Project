import { inject, Injectable } from '@angular/core';
import { API_BASE_URL } from '../../core/api';

/** Nur Lesezugriffe – die Komponente lädt mit httpResource. */
@Injectable({ providedIn: 'root' })
export class StatsApi {
  private readonly api = inject(API_BASE_URL);

  readonly courseUtilizationUrl = `${this.api}/stats/course-utilization`;
  readonly revenuePerPlanUrl = `${this.api}/stats/revenue-per-plan`;
  readonly openPaymentsUrl = `${this.api}/stats/open-payments`;
}
