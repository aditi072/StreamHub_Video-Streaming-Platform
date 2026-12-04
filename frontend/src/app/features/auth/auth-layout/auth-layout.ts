import { Component, input } from '@angular/core';
import { Logo } from '../../../shared/logo/logo';

/**
 * Shared frame for the login and signup pages: dark poster-wall background,
 * centred card with the logo and a title. The form itself is "projected" in
 * through <ng-content>, so each page only writes its own form.
 */
@Component({
  selector: 'app-auth-layout',
  imports: [Logo],
  templateUrl: './auth-layout.html',
  styleUrl: './auth-layout.scss',
})
export class AuthLayout {
  readonly heading = input.required<string>();
  readonly subheading = input('');

  /** 18 fake "posters" for the background wall, each with its own colours. */
  protected readonly posters = Array.from({ length: 18 }, (_, i) => i);
}
