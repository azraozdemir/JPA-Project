import {
  ChangeDetectionStrategy,
  Component,
  computed,
  effect,
  inject,
  input,
  signal,
  untracked,
} from '@angular/core';
import { CurrencyPipe } from '@angular/common';
import { httpResource } from '@angular/common/http';
import { Router } from '@angular/router';
import { form, FormField, FormRoot, min, required } from '@angular/forms/signals';
import { firstValueFrom } from 'rxjs';
import { ErrorService } from '../../core/error.service';
import {
  ContractDto,
  ContractStatus,
  ContractSummaryDto,
  MemberDetailDto,
  MemberDto,
  PaymentMethod,
  PaymentStatus,
  PlanDto,
} from './contract';
import { ContractApi } from './contract.api';

@Component({
  selector: 'app-contract-page',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [FormRoot, FormField, CurrencyPipe],
  templateUrl: './contract-page.html',
  styleUrl: './contract-page.scss',
})
export class ContractPage {
  private readonly contractApi = inject(ContractApi);
  private readonly router = inject(Router);
  private readonly errors = inject(ErrorService);

  /** Query-Parameter ?memberId=…&contractId=… (über withComponentInputBinding) */
  readonly memberId = input<string>();
  readonly contractId = input<string>();

  protected readonly methods: { value: PaymentMethod; label: string }[] = [
    { value: 'CASH', label: 'Bar' },
    { value: 'CARD', label: 'Karte' },
    { value: 'BANK_TRANSFER', label: 'Überweisung' },
  ];

  // ---- 1. Mitglied wählen ------------------------------------------------------
  protected readonly selectedMemberId = computed(() => toId(this.memberId()));

  protected readonly members = httpResource<MemberDto[]>(() => this.contractApi.membersUrl, {
    defaultValue: [],
  });
  protected readonly memberList = computed(() => {
    if (this.members.hasValue()) {
      return this.members.value();
    }
    return [];
  });

  // ---- 2. Vertrag wählen -------------------------------------------------------
  protected readonly memberDetail = httpResource<MemberDetailDto>(() => {
    const memberId = this.selectedMemberId();
    if (memberId === null) {
      return undefined;
    }
    return this.contractApi.memberUrl(memberId);
  });
  protected readonly contractList = computed(() => {
    if (this.memberDetail.hasValue()) {
      return this.memberDetail.value().contracts;
    }
    return [];
  });

  protected readonly selectedContractId = computed(() => {
    const fromUrl = toId(this.contractId());
    if (!this.memberDetail.hasValue()) {
      return fromUrl;
    }
    const contracts = this.contractList();
    if (fromUrl !== null && contracts.some((c) => c.id === fromUrl)) {
      return fromUrl;
    }
    const preselected = preselectContract(contracts);
    if (preselected === null) {
      return null;
    }
    return preselected.id;
  });

  // ---- 3. Vertrag laden --------------------------------------------------------
  protected readonly contract = httpResource<ContractDto>(() => {
    const contractId = this.selectedContractId();
    if (contractId === null) {
      return undefined;
    }
    return this.contractApi.contractUrl(contractId);
  });
  protected readonly loadedContract = computed(() => {
    if (this.contract.hasValue()) {
      return this.contract.value();
    }
    return null;
  });
  protected readonly isCancelled = computed(() => this.loadedContract()?.status === 'CANCELLED');

  // ---- Tarife für den Wechsel --------------------------------------------------
  protected readonly plans = httpResource<PlanDto[]>(() => this.contractApi.plansUrl, {
    defaultValue: [],
  });
  protected readonly selectablePlans = computed(() => {
    const contract = this.loadedContract();
    let allPlans: PlanDto[] = [];
    if (this.plans.hasValue()) {
      allPlans = this.plans.value();
    }
    if (contract === null) {
      return allPlans;
    }
    const latest = contract.nextPlan ?? contract.currentPlan;
    if (latest === null) {
      return allPlans;
    }
    return allPlans.filter((plan) => plan.id !== latest.id);
  });

  // ---- Formular: Tarif wechseln -------------------------------------------------
  protected readonly planModel = signal({ planId: '' });
  protected readonly planForm = form(
    this.planModel,
    (p) => {
      required(p.planId, { message: 'Bitte einen Tarif auswählen' });
    },
    {
      submission: {
        action: async () => {
          const contractId = this.selectedContractId();
          if (contractId === null) {
            return undefined;
          }
          await this.write(() =>
            firstValueFrom(this.contractApi.changePlan(contractId, Number(this.planModel().planId))),
          );
          this.planModel.set({ planId: '' });
          this.planForm().reset();
          return undefined;
        },
      },
    },
  );

  // ---- Formular: Kündigen (mit Bestätigung) -------------------------------------
  protected readonly cancelModel = signal({ endDate: '' });
  protected readonly confirmCancel = signal(false);
  protected readonly cancelForm = form(
    this.cancelModel,
    (c) => {
      required(c.endDate, { message: 'Enddatum ist ein Pflichtfeld' });
    },
    {
      submission: {
        action: async () => {
          this.confirmCancel.set(true);
          return undefined;
        },
      },
    },
  );

  // ---- Formular: neue Zahlung ---------------------------------------------------
  private readonly emptyPayment = { billingMonth: currentMonth(), amount: 0, method: 'CASH' as PaymentMethod };
  protected readonly paymentModel = signal({ ...this.emptyPayment });
  protected readonly paymentForm = form(
    this.paymentModel,
    (p) => {
      required(p.billingMonth, { message: 'Abrechnungsmonat ist ein Pflichtfeld' });
      required(p.amount, { message: 'Betrag ist ein Pflichtfeld' });
      min(p.amount, 0.01, { message: 'Betrag muss größer als 0 sein' });
      required(p.method, { message: 'Bitte eine Zahlungsart auswählen' });
    },
    {
      submission: {
        action: async () => {
          const contractId = this.selectedContractId();
          if (contractId === null) {
            return undefined;
          }
          const ok = await this.write(() =>
            firstValueFrom(this.contractApi.addPayment(contractId, this.paymentModel())),
          );
          if (ok) {
            this.paymentModel.set({ ...this.emptyPayment });
            this.paymentForm().reset();
          }
          return undefined;
        },
      },
    },
  );

  // ---- Zahlung stornieren (mit Bestätigung) -------------------------------------
  protected readonly paymentToCancel = signal<number | null>(null);

  constructor() {
    // Vorausgewählten Vertrag in die URL übernehmen, damit Neuladen/Verlinken denselben Vertrag zeigt
    effect(() => {
      const selected = this.selectedContractId();
      const memberId = this.selectedMemberId();
      if (!this.memberDetail.hasValue() || selected === null || memberId === null) {
        return;
      }
      if (selected !== toId(this.contractId())) {
        untracked(() => this.updateUrl(memberId, selected));
      }
    });
  }

  // ---- Aktionen -------------------------------------------------------------------
  protected selectMember(value: string): void {
    const memberId = toId(value);
    this.confirmCancel.set(false);
    this.paymentToCancel.set(null);
    this.updateUrl(memberId, null);
  }

  protected selectContract(value: string): void {
    this.confirmCancel.set(false);
    this.paymentToCancel.set(null);
    this.updateUrl(this.selectedMemberId(), toId(value));
  }

  protected async cancelContract(): Promise<void> {
    const contractId = this.selectedContractId();
    if (contractId === null) {
      return;
    }
    const ok = await this.write(() =>
      firstValueFrom(this.contractApi.cancel(contractId, this.cancelModel().endDate)),
    );
    this.confirmCancel.set(false);
    if (ok) {
      this.cancelModel.set({ endDate: '' });
      this.cancelForm().reset();
    }
  }

  protected async cancelPayment(paymentId: number): Promise<void> {
    const contractId = this.selectedContractId();
    if (contractId === null) {
      return;
    }
    await this.write(() => firstValueFrom(this.contractApi.cancelPayment(contractId, paymentId)));
    this.paymentToCancel.set(null);
  }

  protected statusLabel(status: ContractStatus): string {
    if (status === 'CANCELLED') {
      return 'gekündigt';
    }
    return 'aktiv';
  }

  protected paymentStatusLabel(status: PaymentStatus): string {
    if (status === 'CANCELLED') {
      return 'storniert';
    }
    return 'gebucht';
  }

  protected methodLabel(method: PaymentMethod): string {
    const found = this.methods.find((m) => m.value === method);
    if (found === undefined) {
      return method;
    }
    return found.label;
  }

  /** Führt einen Schreibzugriff aus und lädt danach Vertrag und Vertragsübersicht neu. */
  private async write(request: () => Promise<unknown>): Promise<boolean> {
    try {
      await request();
      this.errors.clear();
      return true;
    } catch {
      // Fehlermeldung zeigt der errorInterceptor zentral an
      return false;
    } finally {
      this.contract.reload();
      this.memberDetail.reload();
    }
  }

  private updateUrl(memberId: number | null, contractId: number | null): void {
    this.router.navigate([], {
      queryParams: { memberId, contractId },
      replaceUrl: true,
    });
  }
}

function toId(value: string | undefined | null): number | null {
  if (value === undefined || value === null || value === '') {
    return null;
  }
  const id = Number(value);
  if (Number.isNaN(id)) {
    return null;
  }
  return id;
}

function currentMonth(): string {
  const now = new Date();
  return `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}`;
}

function todayIso(): string {
  const now = new Date();
  return `${currentMonth()}-${String(now.getDate()).padStart(2, '0')}`;
}

/** Aktiver Vertrag (bei mehreren der mit dem spätesten Beginn), sonst der zuletzt begonnene. */
function preselectContract(contracts: ContractSummaryDto[]): ContractSummaryDto | null {
  if (contracts.length === 0) {
    return null;
  }
  const today = todayIso();
  const byLatestStart = [...contracts].sort((a, b) => b.startDate.localeCompare(a.startDate));
  const active = byLatestStart.find(
    (c) => c.startDate <= today && (c.endDate === null || c.endDate >= today),
  );
  if (active !== undefined) {
    return active;
  }
  return byLatestStart[0];
}
