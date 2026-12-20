import { Component, computed, inject, signal } from '@angular/core';
import { toObservable, toSignal } from '@angular/core/rxjs-interop';
import { DatePipe } from '@angular/common';
import { catchError, of, switchMap } from 'rxjs';
import { AdminUserService } from '../../../services/admin-user-service';
import {
  ACCOUNT_STATUS_LABELS,
  AccountStatus,
  USER_ROLE_LABELS,
  UserRole,
} from '../../../models/admin/admin-user';
import { FiltersPanel } from '../../shared/filters-panel/filters-panel';
import { Pagination } from '../../shared/pagination/pagination';

@Component({
  selector: 'app-admin-users',
  imports: [DatePipe, FiltersPanel, Pagination],
  templateUrl: './admin-users.html',
})
export class AdminUsers {
  private readonly adminUserService = inject(AdminUserService);

  protected readonly roles = Object.values(UserRole);
  protected readonly statuses = Object.values(AccountStatus);
  protected readonly USER_ROLE_LABELS = USER_ROLE_LABELS;
  protected readonly ACCOUNT_STATUS_LABELS = ACCOUNT_STATUS_LABELS;
  protected readonly AccountStatus = AccountStatus;
  protected readonly pageSizes = [10, 20, 50, 100];

  protected readonly errorMessage = signal('');
  protected readonly searchInput = signal('');
  private readonly search = signal('');
  protected readonly selectedRole = signal<UserRole | ''>('');
  protected readonly selectedStatus = signal<AccountStatus | ''>('');
  protected readonly hasFilters = computed(
    () => !!(this.searchInput() || this.search() || this.selectedRole() || this.selectedStatus()),
  );
  protected readonly sort = signal('createdAt,desc');
  protected readonly page = signal(0);
  protected readonly pageSize = signal(20);

  protected readonly users = toSignal(
    toObservable(
      computed(() => ({
        filter: {
          search: this.search() || undefined,
          role: this.selectedRole() || undefined,
          status: this.selectedStatus() || undefined,
        },
        sort: this.sort(),
        page: this.page(),
        size: this.pageSize(),
      })),
    ).pipe(
      switchMap(({ filter, sort, page, size }) =>
        this.adminUserService.getUsers(filter, sort, page, size).pipe(
          catchError((err) => {
            this.errorMessage.set(`Failed to load users: ${err.error?.detail ?? err.message}`);
            return of(null);
          }),
        ),
      ),
    ),
  );

  protected onSearchInput(event: Event): void {
    this.searchInput.set((event.target as HTMLInputElement).value);
  }

  protected applySearch(): void {
    this.errorMessage.set('');
    this.search.set(this.searchInput().trim());
    this.page.set(0);
  }

  protected clearFilters(): void {
    this.searchInput.set('');
    this.search.set('');
    this.selectedRole.set('');
    this.selectedStatus.set('');
    this.errorMessage.set('');
    this.page.set(0);
  }

  protected onRoleChange(event: Event): void {
    this.selectedRole.set((event.target as HTMLSelectElement).value as UserRole | '');
    this.page.set(0);
  }

  protected onStatusChange(event: Event): void {
    this.selectedStatus.set((event.target as HTMLSelectElement).value as AccountStatus | '');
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
}
