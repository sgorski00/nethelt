import { Component, computed, inject, signal } from '@angular/core';
import { toObservable, toSignal } from '@angular/core/rxjs-interop';
import { DecimalPipe } from '@angular/common';
import { catchError, of, switchMap } from 'rxjs';
import { AdminUserStatisticsService } from '../../../services/admin-user-statistics-service';
import { FiltersPanel } from '../../shared/filters-panel/filters-panel';
import { UserStatisticsChart } from './user-statistics-chart';

const DEFAULT_DAYS = 30;
const DAY_MS = 86_400_000;

function utcDay(offsetDays = 0): string {
  return new Date(Date.now() + offsetDays * DAY_MS).toISOString().slice(0, 10);
}

@Component({
  selector: 'app-admin-user-statistics',
  imports: [DecimalPipe, FiltersPanel, UserStatisticsChart],
  templateUrl: './admin-user-statistics.html',
  styleUrl: './admin-user-statistics.scss',
})
export class AdminUserStatistics {
  private readonly statisticsService = inject(AdminUserStatisticsService);

  protected readonly errorMessage = signal('');
  private readonly reloadCount = signal(0);
  protected readonly from = signal(utcDay(-(DEFAULT_DAYS - 1)));
  protected readonly to = signal(utcDay());
  protected readonly hasFilters = computed(
    () => this.from() !== utcDay(-(DEFAULT_DAYS - 1)) || this.to() !== utcDay(),
  );

  protected readonly statistics = toSignal(
    toObservable(
      computed(() => ({ from: this.from(), to: this.to(), reload: this.reloadCount() })),
    ).pipe(
      switchMap(({ from, to }) =>
        this.statisticsService.getStatistics(from, to).pipe(
          catchError((err) => {
            this.errorMessage.set(
              `Failed to load user statistics: ${err.error?.detail ?? err.message}`,
            );
            return of(null);
          }),
        ),
      ),
    ),
  );

  protected refresh(): void {
    this.errorMessage.set('');
    this.reloadCount.update((count) => count + 1);
  }

  protected onFromChange(event: Event): void {
    const value = (event.target as HTMLInputElement).value;
    if (value) this.setRange(value, this.to());
  }

  protected onToChange(event: Event): void {
    const value = (event.target as HTMLInputElement).value;
    if (value) this.setRange(this.from(), value);
  }

  protected showLastDays(days: number): void {
    this.setRange(utcDay(-(days - 1)), utcDay());
  }

  protected clearFilters(): void {
    this.showLastDays(DEFAULT_DAYS);
  }

  private setRange(from: string, to: string): void {
    this.errorMessage.set('');
    this.from.set(from);
    this.to.set(to);
  }
}
