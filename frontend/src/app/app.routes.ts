import { Routes } from '@angular/router';
import { adminGuard, authGuard, guestGuard } from './core/auth/auth.guards';

// Each page is lazy-loaded: its code is downloaded only when you open it.
export const routes: Routes = [
  {
    path: 'login',
    canActivate: [guestGuard],
    title: 'Sign in · StreamHub',
    loadComponent: () => import('./features/auth/login/login').then((m) => m.Login),
  },
  {
    path: 'register',
    canActivate: [guestGuard],
    title: 'Create account · StreamHub',
    loadComponent: () => import('./features/auth/register/register').then((m) => m.Register),
  },
  {
    path: 'profile',
    canActivate: [authGuard],
    title: 'Your profile · StreamHub',
    loadComponent: () => import('./features/profile/profile').then((m) => m.Profile),
  },
  {
    // Guards run in order: first "are you logged in?", then "are you an admin?"
    path: 'admin/users',
    canActivate: [authGuard, adminGuard],
    title: 'Users · Admin · StreamHub',
    loadComponent: () => import('./features/admin/admin-users/admin-users').then((m) => m.AdminUsers),
  },
  { path: 'admin', redirectTo: 'admin/users', pathMatch: 'full' },
  {
    path: '',
    canActivate: [authGuard],
    title: 'StreamHub',
    loadComponent: () => import('./features/home/home').then((m) => m.Home),
  },
  { path: '**', redirectTo: '' },
];
