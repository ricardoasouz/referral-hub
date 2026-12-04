import { PageResponse, ReferralDetail, ReferralStats, ReferralSummary } from '../referral.models';

// Fictional data for component tests.

export const overdueSummary: ReferralSummary = {
  id: '6f1c2a54-0000-4000-8000-000000000001',
  reference: 'RH-6F1C2A54',
  patientName: 'Siobhan Murphy',
  maskedHealthIdentifier: '****0042',
  specialty: 'NEUROLOGY',
  priority: 'URGENT',
  status: 'RECEIVED',
  channel: 'XML_GATEWAY',
  receivedOn: '2026-11-16',
  slaDueDate: '2026-11-30',
  daysWaiting: 18,
  overdue: true,
};

export const onTimeSummary: ReferralSummary = {
  ...overdueSummary,
  id: '6f1c2a54-0000-4000-8000-000000000002',
  reference: 'RH-0A9B8C7D',
  patientName: 'Aoife Byrne',
  maskedHealthIdentifier: '****7730',
  specialty: 'CARDIOLOGY',
  priority: 'SOON',
  channel: 'JSON_API',
  receivedOn: '2026-12-01',
  slaDueDate: '2027-01-26',
  daysWaiting: 3,
  overdue: false,
};

export const worklistPage: PageResponse<ReferralSummary> = {
  items: [overdueSummary, onTimeSummary],
  page: 0,
  size: 20,
  totalItems: 2,
  totalPages: 1,
};

export const stats: ReferralStats = {
  byStatus: { RECEIVED: 3, TRIAGED: 2, SCHEDULED: 1, COMPLETED: 5, REJECTED: 0 },
  overdue: 1,
};

export const receivedReferral: ReferralDetail = {
  id: onTimeSummary.id,
  reference: onTimeSummary.reference,
  messageId: 'GP0421-2026-000187',
  channel: 'JSON_API',
  status: 'RECEIVED',
  patientName: 'Aoife Byrne',
  patientDateOfBirth: '1984-03-12',
  healthIdentifier: 'IHI-4821-7730',
  referrerName: 'Dr Sean Walsh',
  referrerPracticeCode: 'GP0421',
  specialty: 'CARDIOLOGY',
  requestedPriority: 'SOON',
  triagedPriority: null,
  priority: 'SOON',
  clinicalSummary: 'Exertional chest tightness for six weeks.',
  receivedOn: '2026-12-01',
  slaDueDate: '2027-01-26',
  daysWaiting: 3,
  overdue: false,
  appointmentDate: null,
  rejectionReason: null,
  version: 0,
  history: [
    {
      fromStatus: null,
      toStatus: 'RECEIVED',
      changedAt: '2026-12-01T09:30:00Z',
      changedBy: 'intake:JSON_API',
      note: null,
    },
  ],
  notifications: [],
};
