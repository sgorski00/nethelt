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
        path: 'error-logs',
        loadComponent: () => import('./error-logs/admin-error-logs').then((m) => m.AdminErrorLogs),
      },
    ],
  },
];
