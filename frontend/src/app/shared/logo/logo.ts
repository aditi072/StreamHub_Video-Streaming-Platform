import { Component, input } from '@angular/core';

/**
 * The StreamHub logo: a gradient tile with a play button and two "broadcast" waves,
 * plus the word mark. Drawn as inline SVG, so it stays sharp at any size and needs no image file.
 *
 * Usage: <app-logo />  or  <app-logo [size]="32" [showText]="false" />
 */
@Component({
  selector: 'app-logo',
  templateUrl: './logo.html',
  styleUrl: './logo.scss',
})
export class Logo {
  /** Height of the icon in pixels. */
  readonly size = input(40);
  /** Show "StreamHub" next to the icon. */
  readonly showText = input(true);
}
