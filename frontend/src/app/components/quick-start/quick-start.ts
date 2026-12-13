import { Component, DestroyRef, effect, inject, untracked } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { NavigationEnd, Router, RouterLink } from '@angular/router';
import { filter } from 'rxjs';
import { QuickStartService } from '../../services/quick-start-service';
import { NetworkContextService } from '../../services/network-context-service';

@Component({
  selector: 'app-quick-start',
  imports: [RouterLink],
  templateUrl: './quick-start.html',
  styleUrl: './quick-start.scss',
})
export class QuickStart {
  protected readonly quickStart = inject(QuickStartService);
  private readonly networkContext = inject(NetworkContextService);

  constructor() {
    inject(Router)
      .events.pipe(
        filter((event) => event instanceof NavigationEnd),
        takeUntilDestroyed(inject(DestroyRef)),
      )
      .subscribe(() => this.quickStart.refresh());

    effect(() => {
      this.networkContext.activeNetwork();
      untracked(() => this.quickStart.refresh());
    });
  }
}
