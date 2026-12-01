import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { API_BASE_URL } from '../../core/api';
import { ContractDto, CreatePaymentDto, PaymentDto } from './contract';

@Injectable({ providedIn: 'root' })
export class ContractApi {
  private readonly http = inject(HttpClient);
  private readonly api = inject(API_BASE_URL);

  // ---- URLs für Lesezugriffe mit httpResource ----
  readonly membersUrl = `${this.api}/members`;
  readonly plansUrl = `${this.api}/plans`;

  memberUrl(memberId: number): string {
    return `${this.api}/members/${memberId}`;
  }

  contractUrl(contractId: number): string {
    return `${this.api}/contracts/${contractId}`;
  }

  // ---- Schreibzugriffe mit HttpClient ----
  changePlan(contractId: number, planId: number): Observable<ContractDto> {
    return this.http.put<ContractDto>(`${this.contractUrl(contractId)}/plan`, { planId });
  }

  cancel(contractId: number, endDate: string): Observable<ContractDto> {
    return this.http.put<ContractDto>(`${this.contractUrl(contractId)}/cancel`, { endDate });
  }

  addPayment(contractId: number, payment: CreatePaymentDto): Observable<PaymentDto> {
    return this.http.post<PaymentDto>(`${this.contractUrl(contractId)}/payments`, payment);
  }

  cancelPayment(contractId: number, paymentId: number): Observable<PaymentDto> {
    return this.http.put<PaymentDto>(`${this.contractUrl(contractId)}/payments/${paymentId}/cancel`, {});
  }
}
