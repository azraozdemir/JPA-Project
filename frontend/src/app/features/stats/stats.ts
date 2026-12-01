/** DTOs wie im Backend (at.htl.workloads.stats). */
export interface CourseUtilizationDto {
  sessionId: number;
  courseName: string;
  startTime: string;
  enrollmentCount: number;
  maxParticipants: number;
  utilizationPercent: number;
}

export interface RevenuePerPlanDto {
  planName: string;
  contractCount: number;
  revenue: number;
}

export type OpenPaymentStatus = 'OFFEN' | 'UEBERFAELLIG';

export interface OpenPaymentDto {
  memberId: number;
  memberName: string;
  contractId: number;
  planId: number;
  planName: string;
  owedAmount: number;
  paidAmount: number;
  openAmount: number;
  billingMonth: string;
  status: OpenPaymentStatus;
}
