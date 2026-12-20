import { computed, inject, Injectable, signal } from '@angular/core';
import { environment } from '../../environments/environment';
import { HttpClient, HttpParams } from '@angular/common/http';
import { LoginRequest } from '../models/auth/login-request';
import { LoginResponse } from '../models/auth/login-response';
import { finalize, Observable, shareReplay, tap } from 'rxjs';
import { RegisterRequest } from '../models/auth/register-request';
import { BasicUser } from '../models/user/user-response';
import { Router } from '@angular/router';
import {
  PasswordResetConfirmRequest,
  PasswordResetRequest,
} from '../models/auth/password-reset-request';

const ADMIN_ROLE = 'ROLE_ADMIN';

interface AccessTokenPayload {
  sub?: string;
  roles?: unknown;
}

function readPayload(token: string | null): AccessTokenPayload {
  if (!token) return {};
  try {
    const payload = token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/');
    return JSON.parse(atob(payload)) ?? {};
  } catch {
    return {};
  }
}

function readRoles(payload: AccessTokenPayload): string[] {
  return Array.isArray(payload.roles) ? payload.roles : [];
}

function readUserId(payload: AccessTokenPayload): number | null {
  const userId = Number(payload.sub);
  return payload.sub && Number.isInteger(userId) ? userId : null;
}

@Injectable({
  providedIn: 'root',
})
export class AuthService {
  private readonly jwtTokenKey = 'token';
  private readonly authUrl = `${environment.apiUrl}/auth`;
  private readonly httpClient = inject(HttpClient);
  private readonly router = inject(Router);

  private readonly token = signal(localStorage.getItem(this.jwtTokenKey));
  public readonly isAuthenticated = computed(() => !!this.token());
  private readonly tokenPayload = computed(() => readPayload(this.token()));
  public readonly isAdmin = computed(() => readRoles(this.tokenPayload()).includes(ADMIN_ROLE));
  public readonly currentUserId = computed(() => readUserId(this.tokenPayload()));

  private refreshTokenRequest$: Observable<LoginResponse> | null = null;

  public register(body: RegisterRequest): Observable<BasicUser> {
    return this.httpClient.post<BasicUser>(`${this.authUrl}/register`, body);
  }

  public login(body: LoginRequest): Observable<LoginResponse> {
    return this.httpClient
      .post<LoginResponse>(`${this.authUrl}/login`, body)
      .pipe(tap((res) => this.saveAccessToken(res.token)));
  }

  public refresh(): Observable<LoginResponse> {
    if (!this.refreshTokenRequest$) {
      this.refreshTokenRequest$ = this.httpClient
        .post<LoginResponse>(`${this.authUrl}/refresh`, {}, { withCredentials: true })
        .pipe(
          tap((res) => this.saveAccessToken(res.token)),
          finalize(() => (this.refreshTokenRequest$ = null)),
          shareReplay(1),
        );
    }
    return this.refreshTokenRequest$;
  }

  public logout(): Observable<void> {
    return this.httpClient
      .post<void>(`${this.authUrl}/logout`, {}, { withCredentials: true })
      .pipe(finalize(() => this.clearAccessToken()));
  }

  public requestPasswordReset(request: PasswordResetRequest) {
    return this.httpClient.post<void>(`${this.authUrl}/password-reset/request`, request);
  }

  public confirmPasswordReset(request: PasswordResetConfirmRequest, token: string) {
    const params = new HttpParams().set('token', token);
    return this.httpClient.post<void>(`${this.authUrl}/password-reset/confirm`, request, {
      params,
    });
  }

  public handleUnauthorized(): void {
    this.clearAccessToken();
    this.router.navigate(['/login']);
  }

  public get accessToken(): string | null {
    return localStorage.getItem(this.jwtTokenKey);
  }

  private saveAccessToken(token: string): void {
    localStorage.setItem(this.jwtTokenKey, token);
    this.token.set(token);
  }

  private clearAccessToken(): void {
    localStorage.removeItem(this.jwtTokenKey);
    this.token.set(null);
  }
}
