import { Priority, ReferralStatus, Specialty } from './referral.models';

export const STATUS_LABELS: Record<ReferralStatus, string> = {
  RECEIVED: 'Received',
  TRIAGED: 'Triaged',
  SCHEDULED: 'Scheduled',
  COMPLETED: 'Completed',
  REJECTED: 'Rejected',
};

export const PRIORITY_LABELS: Record<Priority, string> = {
  URGENT: 'Urgent',
  SOON: 'Soon',
  ROUTINE: 'Routine',
};

export const SPECIALTY_LABELS: Record<Specialty, string> = {
  CARDIOLOGY: 'Cardiology',
  DERMATOLOGY: 'Dermatology',
  ENDOCRINOLOGY: 'Endocrinology',
  GASTROENTEROLOGY: 'Gastroenterology',
  NEUROLOGY: 'Neurology',
  ORTHOPAEDICS: 'Orthopaedics',
  RESPIRATORY: 'Respiratory',
  RHEUMATOLOGY: 'Rheumatology',
};

export const CHANNEL_LABELS: Record<'JSON_API' | 'XML_GATEWAY', string> = {
  JSON_API: 'JSON API',
  XML_GATEWAY: 'XML gateway',
};
