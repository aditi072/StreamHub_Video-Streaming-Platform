import { Component, OnInit, inject, signal } from '@angular/core';
import { AuthService, errorMessage } from '../../core/auth/auth.service';
import { Logo } from '../../shared/logo/logo';

/**
 * Landing page after login. For now it proves the backend round trip:
 * it calls the protected GET /api/v1/users/me with the JWT and shows who you are.
 * Video rows are placeholders until the video module exists.
 */
@Component({
  selector: 'app-home',
  imports: [Logo],
  templateUrl: './home.html',
  styleUrl: './home.scss',
})
export class Home implements OnInit {
  protected readonly auth = inject(AuthService);
  protected readonly error = signal<string | null>(null);

  protected readonly rows = ['Trending now', 'New uploads', 'Because you signed up'];
  protected readonly placeholders = Array.from({ length: 6 }, (_, i) => i);

  ngOnInit(): void {
    this.auth.loadCurrentUser().subscribe({
      error: (err) => this.error.set(errorMessage(err)),
    });
  }

  protected logout(): void {
    this.auth.logout();
  }
}
