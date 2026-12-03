import { Component } from '@angular/core';
import { RouterOutlet } from '@angular/router';

/** The root component: just a slot where the current page is shown. */
@Component({
  selector: 'app-root',
  imports: [RouterOutlet],
  template: '<router-outlet />',
})
export class App {}
