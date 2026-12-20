import { Component } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';

@Component({
  selector: 'app-admin',
  imports: [RouterLink, RouterOutlet, RouterLinkActive],
  templateUrl: './admin.html',
  styles: `
    @use 'mixins';

    :host {
      @include mixins.side-nav-host;
    }
  `,
})
export class Admin {}
