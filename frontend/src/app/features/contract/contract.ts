/** DTOs wie im Backend (at.htl.workloads.member, at.htl.workloads.contract). */
export type ContractStatus = 'ACTIVE' | 'CANCELLED';
export type PaymentStatus = 'BOOKED' | 'CANCELLED';
export type PaymentMethod = 'CASH' | 'CARD' | 'BANK_TRANSFER';

export interface MemberDto {
  id: number;
  firstName: string;
  lastName: string;
  memberNumber: string;
}

export interface ContractSummaryDto {
  id: number;
  status: ContractStatus;
  startDate: string;
  endDate: string | null;
  planId: number;
  planName: string;
  planMonthlyPrice: number;
}

export interface MemberDetailDto extends MemberDto {
  contracts: ContractSummaryDto[];
}

export interface PlanDto {
  id: number;
  name: string;
  monthlyPrice: number;
  description: string | null;
  active: boolean;
}

export interface PlanPeriodDto {
  planId: number;
  planName: string;
  monthlyPrice: number;
  validFrom: string;
  validTo: string | null;
}

export interface PaymentDto {
  id: number;
  amount: number;
  paymentDate: string;
  billingMonth: string;
  method: PaymentMethod;
  status: PaymentStatus;
  cancelledAt: string | null;
  planId: number;
  planName: string;
}

export interface ContractDto {
  id: number;
  memberId: number;
  memberName: string;
  status: ContractStatus;
  startDate: string;
  endDate: string | null;
  currentPlan: PlanDto | null;
  nextPlan: PlanDto | null;
  planPeriods: PlanPeriodDto[];
  payments: PaymentDto[];
}

export interface CreatePaymentDto {
  amount: number;
  billingMonth: string;
  method: PaymentMethod;
}
