import { Component, inject } from '@angular/core';
import { RouterLink, RouterLinkActive } from '@angular/router';
import { AuthService } from '../../core/auth/auth.service';
import { Logo } from '../logo/logo';

/**
 * Top bar shown on every signed-in page: logo, links, avatar and sign out.
 * The "Admin" link only appears for ADMINs (adminGuard and the backend still check).
 * Each page loads the current user (home/profile call /users/me, adminGuard does too); the navbar just shows it.
 */
@Component({
  selector: 'app-navbar',
  imports: [Logo, RouterLink, RouterLinkActive],
  templateUrl: './navbar.html',
  styleUrl: './navbar.scss',
})
export class Navbar {
  protected readonly auth = inject(AuthService);

  protected logout(): void {
    this.auth.logout();
  }
}
