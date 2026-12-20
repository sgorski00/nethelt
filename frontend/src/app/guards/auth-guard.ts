import { CanActivateFn, Router } from '@angular/router';
import { inject } from '@angular/core';
import { AuthService } from '../services/auth-service';
import { NetworkContextService } from '../services/network-context-service';

export const requireAuth: CanActivateFn = () =>
  inject(AuthService).isAuthenticated() ? true : inject(Router).createUrlTree(['/login']);

export const requireGuest: CanActivateFn = () => {
  if (!inject(AuthService).isAuthenticated()) return true;

  const hasActiveNetwork = inject(NetworkContextService).getActiveNetworkId() !== null;
  return inject(Router).createUrlTree([hasActiveNetwork ? '/console' : '/networks']);
};

export const requireAdmin: CanActivateFn = () => {
  const authService = inject(AuthService);
  if (!authService.isAuthenticated()) return inject(Router).createUrlTree(['/login']);
  return authService.isAdmin() ? true : inject(Router).createUrlTree(['/networks']);
};
