import { Routes } from '@angular/router';

import { WorklistPage } from './referrals/worklist/worklist-page';

export const routes: Routes = [
  { path: '', component: WorklistPage, title: 'Worklist · Referral Hub' },
  {
    path: 'referrals/new',
    title: 'New referral · Referral Hub',
    loadComponent: () =>
      import('./referrals/new-referral/new-referral-page').then((m) => m.NewReferralPage),
  },
  {
    path: 'referrals/:id',
    title: 'Referral · Referral Hub',
    loadComponent: () =>
      import('./referrals/referral-detail/referral-detail-page').then((m) => m.ReferralDetailPage),
  },
  { path: '**', redirectTo: '' },
];
