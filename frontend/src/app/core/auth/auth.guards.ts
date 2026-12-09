import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { catchError, map, of } from 'rxjs';
import { AuthService } from './auth.service';

// Guards need to be attached to route they Control which pages a user can access

// if someone manually enters a page URL in the browser without logging in
// user has a session (valid access token or refresh token) ? ok else go to login page
export const authGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  return auth.hasSession() ? true : inject(Router).createUrlTree(['/login']);
};

// Prevents already authenticated users from opening login and registration pages.
// if you're already logged in, go straight home not on login
export const guestGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  return auth.hasSession() ? inject(Router).createUrlTree(['/']) : true;
};

/**
 * Only ADMINs may open admin pages. Used AFTER authGuard.
 * It asks the backend who we are (GET /users/me) instead of trusting the role inside the JWT,
 * so a role change by another admin is picked up.
 */
export const adminGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  const router = inject(Router);
  return auth.ensureCurrentUser().pipe(
    map((user) => (user.role === 'ADMIN' ? true : router.createUrlTree(['/']))),
    catchError(() => of(router.createUrlTree(['/login']))),
  );
};
