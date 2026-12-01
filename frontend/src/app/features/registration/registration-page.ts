import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { CurrencyPipe } from '@angular/common';
import { httpResource } from '@angular/common/http';
import { email, form, FormField, FormRoot, max, min, required } from '@angular/forms/signals';
import { firstValueFrom } from 'rxjs';
import { ErrorService } from '../../core/error.service';
import {
  PaymentMethod,
  PlanDto,
  RegistrationModel,
  RegistrationRequest,
  RegistrationResponse,
} from './registration';
import { RegistrationApi } from './registration.api';

type Step = 1 | 2 | 3 | 4;

@Component({
  selector: 'app-registration-page',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [FormRoot, FormField, CurrencyPipe],
  templateUrl: './registration-page.html',
  styleUrl: './registration-page.scss',
})
export class RegistrationPage {
  private readonly registrationApi = inject(RegistrationApi);
  private readonly errors = inject(ErrorService);

  protected readonly steps = ['Persönliche Daten', 'Tarif', 'Erste Zahlung', 'Bestätigung'];
  protected readonly methods: { value: PaymentMethod; label: string }[] = [
    { value: 'CASH', label: 'Bar' },
    { value: 'CARD', label: 'Karte' },
    { value: 'BANK_TRANSFER', label: 'Überweisung' },
  ];

  protected readonly step = signal<Step>(1);
  protected readonly registered = signal<RegistrationResponse | null>(null);
  protected readonly billingMonth = new Date().toLocaleDateString('de-AT', {
    month: 'long',
    year: 'numeric',
  });

  // ---- Lesen mit httpResource ------------------------------------------------
  protected readonly plans = httpResource<PlanDto[]>(() => this.registrationApi.plansUrl, {
    defaultValue: [],
  });
  protected readonly planList = computed(() => {
    if (this.plans.hasValue()) {
      return this.plans.value();
    }
    return [];
  });

  // ---- Formular (Signal Forms) -------------------------------------------------
  private readonly emptyModel: RegistrationModel = {
    firstName: '',
    lastName: '',
    email: '',
    birthDate: '',
    planId: '',
    amount: 0,
    method: 'CASH',
  };
  protected readonly model = signal<RegistrationModel>({ ...this.emptyModel });

  protected readonly selectedPlan = computed(() => {
    const planId = this.model().planId;
    return this.planList().find((plan) => String(plan.id) === planId) ?? null;
  });

  protected readonly regForm = form(
    this.model,
    (reg) => {
      required(reg.firstName, { message: 'Vorname ist ein Pflichtfeld' });
      required(reg.lastName, { message: 'Nachname ist ein Pflichtfeld' });
      required(reg.email, { message: 'E-Mail ist ein Pflichtfeld' });
      email(reg.email, { message: 'Bitte eine gültige E-Mail-Adresse eingeben' });
      required(reg.planId, { message: 'Bitte einen Tarif auswählen' });
      required(reg.amount, { message: 'Betrag ist ein Pflichtfeld' });
      min(reg.amount, 0.01, { message: 'Betrag muss größer als 0 sein' });
      max(reg.amount, () => this.maxAmount(), {
        message: 'Betrag darf den Monatsbeitrag des Tarifs nicht übersteigen',
      });
      required(reg.method, { message: 'Bitte eine Zahlungsart auswählen' });
    },
    {
      submission: {
        action: async () => {
          if (this.step() !== 4) {
            this.next();
            return undefined;
          }
          try {
            const response = await firstValueFrom(this.registrationApi.register(this.toRequest()));
            this.errors.clear();
            this.registered.set(response);
          } catch {
            // Fehlermeldung (z. B. E-Mail bereits verwendet) zeigt der errorInterceptor zentral an
            this.registered.set(null);
          }
          return undefined;
        },
      },
    },
  );

  private maxAmount(): number | undefined {
    const plan = this.selectedPlan();
    if (plan === null) {
      return undefined;
    }
    return plan.monthlyPrice;
  }

  // ---- Schritte -----------------------------------------------------------------
  protected next(): void {
    if (!this.currentStepValid()) {
      return;
    }
    if (this.step() === 2) {
      this.prefillAmount();
    }
    if (this.step() < 4) {
      this.step.update((step) => (step + 1) as Step);
    }
  }

  protected back(): void {
    if (this.step() > 1) {
      this.step.update((step) => (step - 1) as Step);
    }
  }

  protected methodLabel(method: PaymentMethod): string {
    const found = this.methods.find((m) => m.value === method);
    if (found === undefined) {
      return method;
    }
    return found.label;
  }

  protected restart(): void {
    this.model.set({ ...this.emptyModel });
    this.regForm().reset();
    this.registered.set(null);
    this.step.set(1);
  }

  private currentStepValid(): boolean {
    const f = this.regForm;
    if (this.step() === 1) {
      f.firstName().markAsTouched();
      f.lastName().markAsTouched();
      f.email().markAsTouched();
      return f.firstName().valid() && f.lastName().valid() && f.email().valid() && f.birthDate().valid();
    }
    if (this.step() === 2) {
      f.planId().markAsTouched();
      return f.planId().valid();
    }
    if (this.step() === 3) {
      f.amount().markAsTouched();
      f.method().markAsTouched();
      return f.amount().valid() && f.method().valid();
    }
    return f().valid();
  }

  /** Beim ersten Mal den vollen Monatsbeitrag vorschlagen (Teilzahlung bleibt möglich). */
  private prefillAmount(): void {
    const plan = this.selectedPlan();
    if (plan === null) {
      return;
    }
    if (this.model().amount <= 0 || this.model().amount > plan.monthlyPrice) {
      this.model.update((m) => ({ ...m, amount: plan.monthlyPrice }));
    }
  }

  private toRequest(): RegistrationRequest {
    const m = this.model();
    let birthDate: string | null = null;
    if (m.birthDate !== '') {
      birthDate = m.birthDate;
    }
    return {
      member: {
        firstName: m.firstName.trim(),
        lastName: m.lastName.trim(),
        email: m.email.trim(),
        birthDate,
      },
      planId: Number(m.planId),
      firstPayment: { amount: m.amount, method: m.method },
    };
  }
}
