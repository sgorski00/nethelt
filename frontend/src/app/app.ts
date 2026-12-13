import { Component, effect, inject, signal, untracked } from '@angular/core';
import { RouterLink, RouterOutlet } from '@angular/router';
import { Logo } from './components/shared/logo/logo';
import { Navigation } from './components/shared/navigation/navigation';
import { NetworkContextService } from './services/network-context-service';
import { NetworkService } from './services/network-service';
import { AuthService } from './services/auth-service';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, RouterLink, Logo, Navigation],
  templateUrl: './app.html',
  styleUrl: './app.scss',
})
export class App {
  private readonly networkContext = inject(NetworkContextService);
  private readonly networkService = inject(NetworkService);
  private readonly authService = inject(AuthService);
  protected readonly title = signal('nethelt-frontend');

  public readonly currentYear = new Date().getFullYear();

  constructor() {
    effect(() => {
      if (!this.authService.isAuthenticated()) return;

      untracked(() => {
        this.networkService.loadNetworks();
        this.networkContext.load();
      });
    });
  }
}
