import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Injectable, computed, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { Observable, catchError, finalize, of, shareReplay, switchMap, tap, throwError } from 'rxjs';
import { environment } from '../../../environments/environment';
import {
  AuthResponse,
  LoginRequest,
  RegisterRequest,
  UpdateProfileRequest,
  User,
} from './auth.models';

const TOKEN_KEY = 'streamhub.token';
const EXPIRES_AT_KEY = 'streamhub.tokenExpiresAt';
const REFRESH_TOKEN_KEY = 'streamhub.refreshToken';
const REFRESH_EXPIRES_AT_KEY = 'streamhub.refreshExpiresAt';

/* Everything about "who is logged in" lives here: calling the backend's auth endpoints,
   and keeping the access token (15 min) and refresh token (7 days) in localStorage. */

@Injectable({ providedIn: 'root' })    // registers a service with the application's root dependency injector, making a single shared instance available everywhere
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly router = inject(Router);
  private readonly authUrl = `${environment.apiUrl}/auth`;

  /** The current access token (JWT), or null. A signal, so the UI updates on login/logout. */
  private readonly token = signal<string | null>(localStorage.getItem(TOKEN_KEY));

  /** The logged-in user's profile, loaded from /users/me. */
  readonly currentUser = signal<User | null>(null);

  readonly isLoggedIn = computed(() => this.token() !== null);

  /** Only used to show or hide admin links. The backend checks the role again on every admin call. */
  readonly isAdmin = computed(() => this.currentUser()?.role === 'ADMIN');

  /** While a refresh call is running, every caller shares it instead of starting another one. */
  private refreshInFlight$: Observable<AuthResponse> | null = null;

  register(request: RegisterRequest): Observable<User> {
    return this.http.post<User>(`${this.authUrl}/register`, request);
  }

  login(request: LoginRequest): Observable<AuthResponse> {
    return this.http
      .post<AuthResponse>(`${this.authUrl}/login`, request)
      .pipe(tap((response) => this.storeTokens(response)));   // tap performs a side effect when the response arrives(saving the tokens in localStorage and updating the token Signal).
  }

  /** Sign up, then log straight in with the same email + password. */
  registerAndLogin(request: RegisterRequest): Observable<AuthResponse> {
    return this.register(request).pipe(
      switchMap(() => this.login({ email: request.email, password: request.password })),   //switchMap subscribes to the login Observable after registration emits successfully(Observable chaining). If registration fails, the login request is never executed.
    );
  }

  /**
   * Swap the refresh token for a new access + refresh token pair (POST /auth/refresh).
   * If it fails (expired, revoked, account disabled), the session is over: back to login.
   */
  refreshTokens(): Observable<AuthResponse> {
    if (!this.refreshInFlight$) {
      const refreshToken = localStorage.getItem(REFRESH_TOKEN_KEY);
      this.refreshInFlight$ = this.http
        .post<AuthResponse>(`${this.authUrl}/refresh`, { refreshToken })
        .pipe(
          tap((response) => this.storeTokens(response)),
          catchError((error: unknown) => {
            this.clearSession();
            this.router.navigate(['/login']);
            return throwError(() => error);
          }),
          finalize(() => (this.refreshInFlight$ = null)),
          shareReplay(1),   //  if three API calls notice the expiry at the same moment, they share one refresh request instead of firing three (the second and third would fail, because rotation revokes the token after the first use).
        );
    }
    return this.refreshInFlight$;
  }

  loadCurrentUser(): Observable<User> {
    return this.http
      .get<User>(`${environment.apiUrl}/users/me`)
      .pipe(tap((user) => this.currentUser.set(user)));
  }

  /** The user we already have, or load it once. Used by the admin guard. */
  ensureCurrentUser(): Observable<User> {
    const user = this.currentUser();
    return user ? of(user) : this.loadCurrentUser();
  }

  updateProfile(request: UpdateProfileRequest): Observable<User> {
    return this.http
      .put<User>(`${environment.apiUrl}/users/me`, request)
      .pipe(tap((user) => this.currentUser.set(user)));
  }

  /** Revoke the refresh token on the server (fire and forget), then clear everything locally. */
  logout(): void {
    const refreshToken = localStorage.getItem(REFRESH_TOKEN_KEY);
    if (refreshToken) {
      this.http.post(`${this.authUrl}/logout`, { refreshToken }).subscribe({ error: () => {} });
    }
    this.clearSession();
    this.router.navigate(['/login']);
  }

  /** The access token if it's still valid, otherwise null (the interceptor will then refresh). */
  getToken(): string | null {
    const expiresAt = Number(localStorage.getItem(EXPIRES_AT_KEY) ?? 0);
    return this.token() && Date.now() < expiresAt ? this.token() : null;
  }

  /** True while we hold a refresh token that hasn't expired. */
  canRefresh(): boolean {
    const expiresAt = Number(localStorage.getItem(REFRESH_EXPIRES_AT_KEY) ?? 0);
    return !!localStorage.getItem(REFRESH_TOKEN_KEY) && Date.now() < expiresAt;
  }

  /** "Logged in" = a valid access token, or a refresh token we can trade for one. Used by the guards. */
  hasSession(): boolean {
    return this.getToken() !== null || this.canRefresh();
  }

  private storeTokens(response: AuthResponse): void {
    const now = Date.now();
    localStorage.setItem(TOKEN_KEY, response.accessToken);
    localStorage.setItem(EXPIRES_AT_KEY, String(now + response.expiresInSeconds * 1000));
    localStorage.setItem(REFRESH_TOKEN_KEY, response.refreshToken);
    localStorage.setItem(REFRESH_EXPIRES_AT_KEY, String(now + response.refreshExpiresInSeconds * 1000));
    this.token.set(response.accessToken);
  }

  private clearSession(): void {
    [TOKEN_KEY, EXPIRES_AT_KEY, REFRESH_TOKEN_KEY, REFRESH_EXPIRES_AT_KEY].forEach((key) =>
      localStorage.removeItem(key),
    );
    this.token.set(null);
    this.currentUser.set(null);
  }
}

/** Turns a backend error into a sentence we can show the user. */
export function errorMessage(error: unknown): string {
  if (error instanceof HttpErrorResponse) {
    if (error.status === 0) {
      return 'Cannot reach the server. Is the backend running on port 8080?';
    }
    // Spring Boot error body: { status, error, message, path }
    const message = error.error?.message;
    if (typeof message === 'string' && message && !message.startsWith('Validation failed')) {
      return message;
    }
    if (error.status === 400) {
      return 'Please check the form and try again.';
    }
    if (error.status === 403) {
      return 'You do not have permission to do that.';
    }
  }
  return 'Something went wrong. Please try again.';
}
