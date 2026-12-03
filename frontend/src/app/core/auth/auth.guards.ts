import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from './auth.service';

// Guards need to be attached to route they Control which pages a user can access

// if someone manually enters /dashboard in the browser without logging in
// user has token ? ok else go to login page
export const authGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  return auth.getToken() ? true : inject(Router).createUrlTree(['/login']);
};

// Prevents already authenticated users from opening login and registration pages.
// if you're already logged in, go straight home not on login
export const guestGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  return auth.getToken() ? inject(Router).createUrlTree(['/']) : true;
};
