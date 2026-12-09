import { HttpErrorResponse, HttpInterceptorFn, HttpRequest } from '@angular/common/http';
import { inject } from '@angular/core';
import { Observable, catchError, map, of, switchMap, throwError } from 'rxjs';
import { environment } from '../../../environments/environment';
import { AuthService } from './auth.service';

/**  interceptors need to be registered with Angular
 * they run on every HTTP call the app makes (the frontend twin of JwtAuthenticationFilter).
 * 1. Adds "Authorization: Bearer <token>" to API calls.
 * 2. Access token expired? Gets a new one with the refresh token FIRST, then sends the call.
 * 3. API still answers 401? Tries one refresh and retries the call once. If that fails, logs out.
 */
export const authInterceptor: HttpInterceptorFn = (request, next) => {
  const auth = inject(AuthService);
  const isApiCall = request.url.startsWith(environment.apiUrl);
  const isAuthCall = request.url.startsWith(`${environment.apiUrl}/auth/`);
  if (!isApiCall || isAuthCall) {
    // external URLs, and login/register/refresh/logout themselves, go out untouched
    return next(request);
  }

  // Requests are immutable, so we send a modified copy.
  const withToken = (token: string | null): HttpRequest<unknown> =>
    token ? request.clone({ setHeaders: { Authorization: `Bearer ${token}` } }) : request;

  // Step 2: a valid token now, or refresh first
  const currentToken = auth.getToken();
  const token$: Observable<string | null> =
    currentToken || !auth.canRefresh()
      ? of(currentToken)
      : auth.refreshTokens().pipe(map((response) => response.accessToken));

  return token$.pipe(
    switchMap((token) => next(withToken(token))),
    catchError((error: unknown) => {
      const rejected = error instanceof HttpErrorResponse && error.status === 401;
      const fromAuthEndpoint = error instanceof HttpErrorResponse && !!error.url?.includes('/auth/');
      if (rejected && !fromAuthEndpoint) {
        // Step 3: the server refused our token (disabled account, server restarted with a new secret, ...)
        if (auth.canRefresh()) {
          return auth.refreshTokens().pipe(switchMap((response) => next(withToken(response.accessToken))));
        }
        auth.logout();
      }
      return throwError(() => error);
    }),
  );
};
