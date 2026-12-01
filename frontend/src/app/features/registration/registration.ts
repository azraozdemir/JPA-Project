/** DTOs wie im Backend (at.htl.workloads.registration, at.htl.workloads.contract.PlanDto). */
export type PaymentMethod = 'CASH' | 'CARD' | 'BANK_TRANSFER';

export interface PlanDto {
  id: number;
  name: string;
  monthlyPrice: number;
  description: string | null;
  active: boolean;
}

export interface RegistrationRequest {
  member: {
    firstName: string;
    lastName: string;
    email: string;
    birthDate: string | null;
  };
  planId: number;
  firstPayment: {
    amount: number;
    method: PaymentMethod;
  };
}

export interface RegistrationResponse {
  member: {
    id: number;
    firstName: string;
    lastName: string;
    email: string;
    memberNumber: string;
  };
  contract: {
    id: number;
    startDate: string;
    currentPlan: { name: string; monthlyPrice: number } | null;
    payments: { id: number; amount: number; billingMonth: string; status: string }[];
  };
}

/** Formularmodell; planId als Text, weil ein <select> immer Text liefert. */
export interface RegistrationModel {
  firstName: string;
  lastName: string;
  email: string;
  birthDate: string;
  planId: string;
  amount: number;
  method: PaymentMethod;
}
