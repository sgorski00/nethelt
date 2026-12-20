import { TestBed } from '@angular/core/testing';
import {
  ActivatedRouteSnapshot,
  provideRouter,
  RouterStateSnapshot,
  UrlTree,
} from '@angular/router';
import { AuthService } from '../services/auth-service';
import { NetworkContextService } from '../services/network-context-service';
import { requireAdmin, requireAuth, requireGuest } from './auth-guard';

describe('auth guards', () => {
  let authenticated: boolean;
  let admin: boolean;
  let activeNetworkId: number | null;

  beforeEach(() => {
    authenticated = false;
    admin = false;
    activeNetworkId = null;
    TestBed.configureTestingModule({
      providers: [
        provideRouter([]),
        {
          provide: AuthService,
          useValue: { isAuthenticated: () => authenticated, isAdmin: () => admin },
        },
        {
          provide: NetworkContextService,
          useValue: { getActiveNetworkId: () => activeNetworkId },
        },
      ],
    });
  });

  const run = (guard: typeof requireAuth) =>
    TestBed.runInInjectionContext(() =>
      guard({} as ActivatedRouteSnapshot, {} as RouterStateSnapshot),
    );

  it('requireAuth allows authenticated user', () => {
    authenticated = true;
    expect(run(requireAuth)).toBe(true);
  });

  it('requireAuth redirects anonymous user to /login', () => {
    const result = run(requireAuth) as UrlTree;
    expect(result.toString()).toBe('/login');
  });

  it('requireGuest allows anonymous user', () => {
    expect(run(requireGuest)).toBe(true);
  });

  it('requireGuest redirects authenticated user without active network to /networks', () => {
    authenticated = true;
    const result = run(requireGuest) as UrlTree;
    expect(result.toString()).toBe('/networks');
  });

  it('requireGuest redirects authenticated user with active network to /console', () => {
    authenticated = true;
    activeNetworkId = 1;
    const result = run(requireGuest) as UrlTree;
    expect(result.toString()).toBe('/console');
  });

  it('requireAdmin allows admin', () => {
    authenticated = true;
    admin = true;
    expect(run(requireAdmin)).toBe(true);
  });

  it('requireAdmin redirects user without admin role to /networks', () => {
    authenticated = true;
    const result = run(requireAdmin) as UrlTree;
    expect(result.toString()).toBe('/networks');
  });

  it('requireAdmin redirects anonymous user to /login', () => {
    const result = run(requireAdmin) as UrlTree;
    expect(result.toString()).toBe('/login');
  });
});
