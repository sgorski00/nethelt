import { Component, effect, inject, signal, untracked } from '@angular/core';
import { RouterLink, RouterOutlet } from '@angular/router';
import { Logo } from './components/shared/logo/logo';
import { Navigation } from './components/shared/navigation/navigation';
import { NetworkContextService } from './services/network-context-service';
import { NetworkService } from './services/network-service';
import { AuthService } from './services/auth-service';
import { QuickStart } from './components/quick-start/quick-start';
import { QuickStartService } from './services/quick-start-service';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, RouterLink, Logo, Navigation, QuickStart],
  templateUrl: './app.html',
  styleUrl: './app.scss',
})
export class App {
  private readonly networkContext = inject(NetworkContextService);
  private readonly networkService = inject(NetworkService);
  private readonly authService = inject(AuthService);
  protected readonly title = signal('nethelt-frontend');
  protected readonly isAuthenticated = this.authService.isAuthenticated;
  private readonly quickStart = inject(QuickStartService);
  protected readonly quickStartVisible = this.quickStart.visible;

  public readonly currentYear = new Date().getFullYear();

  constructor() {
    effect(() => {
      if (!this.authService.isAuthenticated()) {
        untracked(() => this.quickStart.clear());
        return;
      }

      untracked(() => {
        this.networkService.loadNetworks();
        this.networkContext.load();
        this.quickStart.load();
      });
    });
  }
}
