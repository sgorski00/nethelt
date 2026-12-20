import { Component, computed, inject, signal } from '@angular/core';
import { toObservable, toSignal } from '@angular/core/rxjs-interop';
import { DatePipe } from '@angular/common';
import { Dialog } from '@angular/cdk/dialog';
import { catchError, of, switchMap } from 'rxjs';
import { AdminErrorLogService } from '../../../services/admin-error-log-service';
import { ErrorLogSummary } from '../../../models/admin/error-log';
import { FiltersPanel } from '../../shared/filters-panel/filters-panel';
import { Pagination } from '../../shared/pagination/pagination';
import { ErrorLogDetails } from './error-log-details/error-log-details';

@Component({
  selector: 'app-admin-error-logs',
  imports: [DatePipe, FiltersPanel, Pagination],
  templateUrl: './admin-error-logs.html',
  styleUrl: './admin-error-logs.scss',
})
export class AdminErrorLogs {
  private readonly errorLogService = inject(AdminErrorLogService);
  private readonly dialog = inject(Dialog);

  protected readonly pageSizes = [10, 20, 50, 100];

  protected readonly errorMessage = signal('');
  private readonly reloadCount = signal(0);
  protected readonly searchInput = signal('');
  private readonly search = signal('');
  protected readonly from = signal('');
  protected readonly to = signal('');
  protected readonly hasFilters = computed(
    () => !!(this.searchInput() || this.search() || this.from() || this.to()),
  );
  protected readonly sort = signal('occurredAt,desc');
  protected readonly page = signal(0);
  protected readonly pageSize = signal(20);

  protected readonly errorLogs = toSignal(
    toObservable(
      computed(() => ({
        filter: {
          search: this.search() || undefined,
          from: this.toIsoString(this.from()),
          to: this.toIsoString(this.to()),
        },
        sort: this.sort(),
        page: this.page(),
        size: this.pageSize(),
        reload: this.reloadCount(),
      })),
    ).pipe(
      switchMap(({ filter, sort, page, size }) =>
        this.errorLogService.getErrorLogs(filter, sort, page, size).pipe(
          catchError((err) => {
            this.errorMessage.set(`Failed to load error logs: ${err.error?.detail ?? err.message}`);
            return of(null);
          }),
        ),
      ),
    ),
  );

  protected openDetails(errorLog: ErrorLogSummary): void {
    this.dialog.open(ErrorLogDetails, { data: { errorLogId: errorLog.id } });
  }

  protected refresh(): void {
    this.errorMessage.set('');
    this.reloadCount.update((count) => count + 1);
  }

  protected onSearchInput(event: Event): void {
    this.searchInput.set((event.target as HTMLInputElement).value);
  }

  protected applySearch(): void {
    this.errorMessage.set('');
    this.search.set(this.searchInput().trim());
    this.page.set(0);
  }

  protected onFromChange(event: Event): void {
    this.from.set((event.target as HTMLInputElement).value);
    this.page.set(0);
  }

  protected onToChange(event: Event): void {
    this.to.set((event.target as HTMLInputElement).value);
    this.page.set(0);
  }

  protected clearFilters(): void {
    this.searchInput.set('');
    this.search.set('');
    this.from.set('');
    this.to.set('');
    this.errorMessage.set('');
    this.page.set(0);
  }

  protected onSortChange(event: Event): void {
    this.sort.set((event.target as HTMLSelectElement).value);
    this.page.set(0);
  }

  protected onPageChange(page: number): void {
    this.page.set(page);
  }

  protected onPageSizeChange(event: Event): void {
    this.pageSize.set(Number((event.target as HTMLSelectElement).value));
    this.page.set(0);
  }

  private toIsoString(value: string): string | undefined {
    return value ? new Date(value).toISOString() : undefined;
  }
}
