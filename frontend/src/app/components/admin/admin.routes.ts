import { Routes } from '@angular/router';

export const adminRoutes: Routes = [
  {
    path: '',
    loadComponent: () => import('./admin').then((m) => m.Admin),
    children: [
      { path: '', pathMatch: 'full', redirectTo: 'users' },
      {
        path: 'users',
        loadComponent: () => import('./users/admin-users').then((m) => m.AdminUsers),
      },
      {
        path: 'user-statistics',
        loadComponent: () =>
          import('./user-statistics/admin-user-statistics').then((m) => m.AdminUserStatistics),
      },
      {
        path: 'error-logs',
        loadComponent: () => import('./error-logs/admin-error-logs').then((m) => m.AdminErrorLogs),
      },
      {
        path: 'scheduled-jobs',
        loadComponent: () =>
          import('./scheduled-jobs/admin-scheduled-jobs').then((m) => m.AdminScheduledJobs),
      },
    ],
  },
];
