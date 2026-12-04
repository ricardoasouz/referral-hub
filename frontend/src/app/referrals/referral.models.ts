// Types mirroring the Spring Boot API (see docs/api.md and /v3/api-docs).

export const STATUSES = ['RECEIVED', 'TRIAGED', 'SCHEDULED', 'COMPLETED', 'REJECTED'] as const;
export type ReferralStatus = (typeof STATUSES)[number];

export const PRIORITIES = ['URGENT', 'SOON', 'ROUTINE'] as const;
export type Priority = (typeof PRIORITIES)[number];

export const SPECIALTIES = [
  'CARDIOLOGY',
  'DERMATOLOGY',
  'ENDOCRINOLOGY',
  'GASTROENTEROLOGY',
  'NEUROLOGY',
  'ORTHOPAEDICS',
  'RESPIRATORY',
  'RHEUMATOLOGY',
] as const;
export type Specialty = (typeof SPECIALTIES)[number];

export type Channel = 'JSON_API' | 'XML_GATEWAY';

export interface ReferralSummary {
  id: string;
  reference: string;
  patientName: string;
  maskedHealthIdentifier: string;
  specialty: Specialty;
  priority: Priority;
  status: ReferralStatus;
  channel: Channel;
  receivedOn: string;
  slaDueDate: string;
  daysWaiting: number;
  overdue: boolean;
}

export interface StatusChangeView {
  fromStatus: ReferralStatus | null;
  toStatus: ReferralStatus;
  changedAt: string;
  changedBy: string;
  note: string | null;
}

export interface NotificationView {
  eventType: string;
  message: string;
  receivedAt: string;
}

export interface ReferralDetail {
  id: string;
  reference: string;
  messageId: string;
  channel: Channel;
  status: ReferralStatus;
  patientName: string;
  patientDateOfBirth: string;
  healthIdentifier: string;
  referrerName: string;
  referrerPracticeCode: string;
  specialty: Specialty;
  requestedPriority: Priority;
  triagedPriority: Priority | null;
  priority: Priority;
  clinicalSummary: string;
  receivedOn: string;
  slaDueDate: string;
  daysWaiting: number;
  overdue: boolean;
  appointmentDate: string | null;
  rejectionReason: string | null;
  version: number;
  history: StatusChangeView[];
  notifications: NotificationView[];
}

export interface PageResponse<T> {
  items: T[];
  page: number;
  size: number;
  totalItems: number;
  totalPages: number;
}

export interface ReferralStats {
  byStatus: Record<ReferralStatus, number>;
  overdue: number;
}

export interface CreateReferralRequest {
  messageId: string;
  patient: { name: string; dateOfBirth: string; healthIdentifier: string };
  referrer: { name: string; practiceCode: string };
  specialty: Specialty;
  requestedPriority: Priority;
  clinicalSummary: string;
}

export interface TriageRequest {
  priority: Priority;
  note: string | null;
  clinician: string;
  version: number;
}

export interface ScheduleRequest {
  appointmentDate: string;
  clinician: string;
  version: number;
}

export interface CompleteRequest {
  clinician: string;
  version: number;
}

export interface RejectRequest {
  reason: string;
  clinician: string;
  version: number;
}

export interface SlaReportResult {
  runDate: string;
  status: string;
  rows: number;
  downloadUrl: string;
}

export interface WorklistFilter {
  status: ReferralStatus | '';
  priority: Priority | '';
  specialty: Specialty | '';
  overdue: boolean;
}

export const EMPTY_FILTER: WorklistFilter = {
  status: '',
  priority: '',
  specialty: '',
  overdue: false,
};
