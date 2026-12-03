import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { catchError, throwError } from 'rxjs';
import { environment } from '../../../environments/environment';
import { AuthService } from './auth.service';

/**  interceptors need to be registered with Angular
 * they run on every HTTP call the app makes (the frontend twin of JwtAuthenticationFilter).
 * 1. Adds "Authorization: Bearer <token>" to APIs.
 * 2. If the API answers 401 (token expired or invalid), logs the user out.
 */
export const authInterceptor: HttpInterceptorFn = (request, next) => {
  const auth = inject(AuthService);
  const isApiCall = request.url.startsWith(environment.apiUrl);
  if (!isApiCall) {   // ensures that token checking is not done for any external APIs
    return next(request);
  }
  const token = auth.getToken();
  const isAuthCall = request.url.startsWith(`${environment.apiUrl}/auth/`);

  if (token && isApiCall && !isAuthCall) {
    // Requests are immutable, so we send a modified copy.
    request = request.clone({ setHeaders: { Authorization: `Bearer ${token}` } });
  }

  return next(request).pipe(
    catchError((error: unknown) => {
      if (error instanceof HttpErrorResponse && error.status === 401 && !isAuthCall) {
        auth.logout();
      }
      return throwError(() => error);
    }),
  );
};
