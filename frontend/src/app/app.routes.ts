import { Routes } from '@angular/router';
import { requireAdmin, requireAuth, requireGuest } from './guards/auth-guard';

export const routes: Routes = [
  {
    path: '',
    pathMatch: 'full',
    loadComponent: () => import('./components/landing/landing').then((m) => m.Landing),
    canActivate: [requireGuest],
  },
  {
    path: 'login',
    loadComponent: () => import('./components/auth/login/login').then((m) => m.Login),
    canActivate: [requireGuest],
  },
  {
    path: 'register',
    loadComponent: () => import('./components/auth/register/register').then((m) => m.Register),
    canActivate: [requireGuest],
  },
  {
    path: 'password-reset',
    loadChildren: () =>
      import('./components/auth/password-reset/password-reset.routes').then(
        (m) => m.passwordResetRoutes,
      ),
    canActivate: [requireGuest],
  },
  {
    path: 'profile',
    loadComponent: () => import('./components/profile/profile').then((m) => m.Profile),
    canActivate: [requireAuth],
  },
  {
    path: 'notifications/preferences',
    loadComponent: () =>
      import('./components/notifications/notification-preferences-dialog/notification-preferences-dialog').then(
        (m) => m.NotificationPreferencesDialog,
      ),
    canActivate: [requireAuth],
  },
  {
    path: 'help',
    loadComponent: () => import('./components/help/help').then((m) => m.Help),
    canActivate: [requireAuth],
  },
  {
    path: 'oauth2',
    loadChildren: () =>
      import('./components/auth/oauth2-callback/oauth2.routes').then((m) => m.oauth2Routes),
  },
  {
    path: 'networks',
    loadChildren: () =>
      import('./components/networks/networks.routes').then((m) => m.networksRoutes),
    canActivate: [requireAuth],
  },
  {
    path: 'console',
    loadChildren: () => import('./components/console/console.routes').then((m) => m.consoleRoutes),
    canActivate: [requireAuth],
  },
  {
    path: 'admin',
    loadChildren: () => import('./components/admin/admin.routes').then((m) => m.adminRoutes),
    canActivate: [requireAdmin],
  },
];
