import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Injectable, computed, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { Observable, switchMap, tap } from 'rxjs';
import { environment } from '../../../environments/environment';
import { AuthResponse, LoginRequest, RegisterRequest, User } from './auth.models';

const TOKEN_KEY = 'streamhub.token';
const EXPIRES_AT_KEY = 'streamhub.tokenExpiresAt';

/* Everything about "who is logged in" lives here, calling the backend's auth endpoints, and keeping the JWT in localStorage. */

@Injectable({ providedIn: 'root' })    // registers a service with the application's root dependency injector, making a single shared instance available everywhere
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly router = inject(Router);
  private readonly authUrl = `${environment.apiUrl}/auth`;

  /** The current JWT, or null. A signal, so the UI updates on login/logout. */
  private readonly token = signal<string | null>(this.readStoredToken());

  /** The logged-in user's profile, loaded from /users/me. */
  readonly currentUser = signal<User | null>(null);

  readonly isLoggedIn = computed(() => this.token() !== null);

  register(request: RegisterRequest): Observable<User> {
    return this.http.post<User>(`${this.authUrl}/register`, request);
  }

  login(request: LoginRequest): Observable<AuthResponse> {
    return this.http
      .post<AuthResponse>(`${this.authUrl}/login`, request)
      .pipe(tap((response) => this.storeToken(response)));   // tap performs a side effect when the response arrives(saving the JWT in localStorage and updating the token Signal).
  }

  /** Sign up, then log straight in with the same email + password. */
  registerAndLogin(request: RegisterRequest): Observable<AuthResponse> {
    return this.register(request).pipe(
      switchMap(() => this.login({ email: request.email, password: request.password })),   //switchMap subscribes to the login Observable after registration emits successfully(Observable chaining). If registration fails, the login request is never executed.
    );
  }

  loadCurrentUser(): Observable<User> {
    return this.http
      .get<User>(`${environment.apiUrl}/users/me`)
      .pipe(tap((user) => this.currentUser.set(user)));
  }

  logout(): void {
    localStorage.removeItem(TOKEN_KEY);
    localStorage.removeItem(EXPIRES_AT_KEY);
    this.token.set(null);
    this.currentUser.set(null);
    this.router.navigate(['/login']);
  }

  getToken(): string | null {
    // The token may have expired since the page loaded.
    if (this.token() && this.isExpired()) {
      this.logout();
      return null;
    }
    return this.token();
  }

  private storeToken(response: AuthResponse): void {
    const expiresAt = Date.now() + response.expiresInSeconds * 1000;
    localStorage.setItem(TOKEN_KEY, response.accessToken);
    localStorage.setItem(EXPIRES_AT_KEY, String(expiresAt));
    this.token.set(response.accessToken);
  }

  private readStoredToken(): string | null {
    const token = localStorage.getItem(TOKEN_KEY);
    return token && !this.isExpired() ? token : null;
  }

  private isExpired(): boolean {
    const expiresAt = Number(localStorage.getItem(EXPIRES_AT_KEY) ?? 0);
    return Date.now() >= expiresAt;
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
  }
  return 'Something went wrong. Please try again.';
}
