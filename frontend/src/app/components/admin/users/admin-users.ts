import { Component, computed, inject, signal } from '@angular/core';
import { toObservable, toSignal } from '@angular/core/rxjs-interop';
import { DatePipe } from '@angular/common';
import { Dialog } from '@angular/cdk/dialog';
import { catchError, Observable, of, switchMap } from 'rxjs';
import { AdminUserService } from '../../../services/admin-user-service';
import { AuthService } from '../../../services/auth-service';
import {
  ACCOUNT_STATUS_LABELS,
  AccountStatus,
  AdminUser,
  USER_ROLE_LABELS,
  UserRole,
} from '../../../models/admin/admin-user';
import { FiltersPanel } from '../../shared/filters-panel/filters-panel';
import { Pagination } from '../../shared/pagination/pagination';
import { ConfirmDialog } from '../../shared/confirm-dialog/confirm-dialog';

@Component({
  selector: 'app-admin-users',
  imports: [DatePipe, FiltersPanel, Pagination],
  templateUrl: './admin-users.html',
  styleUrl: './admin-users.scss',
})
export class AdminUsers {
  private readonly adminUserService = inject(AdminUserService);
  private readonly authService = inject(AuthService);
  private readonly dialog = inject(Dialog);

  protected readonly roles = Object.values(UserRole);
  protected readonly statuses = Object.values(AccountStatus);
  protected readonly USER_ROLE_LABELS = USER_ROLE_LABELS;
  protected readonly ACCOUNT_STATUS_LABELS = ACCOUNT_STATUS_LABELS;
  protected readonly AccountStatus = AccountStatus;
  protected readonly pageSizes = [10, 20, 50, 100];

  protected readonly errorMessage = signal('');
  protected readonly successMessage = signal('');
  protected readonly changingRoleUserId = signal<number | null>(null);
  protected readonly changingStatusUserId = signal<number | null>(null);
  protected readonly resettingPasswordUserId = signal<number | null>(null);
  private readonly reloadCount = signal(0);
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
        reload: this.reloadCount(),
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

  protected isOwnAccount(user: AdminUser): boolean {
    return user.id === this.authService.currentUserId();
  }

  protected canChangeRole(user: AdminUser): boolean {
    return (
      user.status === AccountStatus.ACTIVE &&
      !this.isOwnAccount(user) &&
      this.changingRoleUserId() === null
    );
  }

  protected onUserRoleChange(user: AdminUser, event: Event): void {
    const select = event.target as HTMLSelectElement;
    const role = select.value as UserRole;
    this.errorMessage.set('');
    this.successMessage.set('');
    this.changingRoleUserId.set(user.id);
    this.adminUserService.changeRole(user.id, role).subscribe({
      next: (changed) => {
        this.changingRoleUserId.set(null);
        this.successMessage.set(
          `Role of ${changed.email} changed to ${USER_ROLE_LABELS[changed.role]}. ` +
            'It applies on their next token refresh.',
        );
        this.reloadCount.update((count) => count + 1);
      },
      error: (err) => {
        this.changingRoleUserId.set(null);
        select.value = user.role;
        this.errorMessage.set(`Failed to change role: ${err.error?.detail ?? err.message}`);
      },
    });
  }

  protected deleteUser(user: AdminUser): void {
    this.dialog
      .open(ConfirmDialog, {
        data: {
          title: `Delete ${user.email}`,
          message:
            'The user will be logged out and will not be able to log in. ' +
            'You can restore the account later.',
          confirmText: user.email,
          reversible: true,
        },
      })
      .closed.subscribe((confirmed) => {
        if (!confirmed) return;
        this.changeStatus(user, this.adminUserService.deleteUser(user.id), 'deleted', 'delete');
      });
  }

  protected restoreUser(user: AdminUser): void {
    this.dialog
      .open(ConfirmDialog, {
        data: {
          title: `Restore ${user.email}`,
          message: 'The user will be able to log in again.',
          confirmText: user.email,
          reversible: true,
        },
      })
      .closed.subscribe((confirmed) => {
        if (!confirmed) return;
        this.changeStatus(user, this.adminUserService.restoreUser(user.id), 'restored', 'restore');
      });
  }

  protected canResetPassword(user: AdminUser): boolean {
    return (
      user.status === AccountStatus.ACTIVE &&
      user.isLocal &&
      !this.isOwnAccount(user) &&
      this.resettingPasswordUserId() === null
    );
  }

  protected resetPasswordTitle(user: AdminUser): string {
    if (user.status === AccountStatus.DELETED) return 'Restore the account first';
    if (this.isOwnAccount(user)) return 'Change your own password in your profile';
    if (!user.isLocal) return 'The user signs in only with an external provider';
    return 'Send a password reset link to the user';
  }

  protected resetPassword(user: AdminUser): void {
    this.dialog
      .open(ConfirmDialog, {
        data: {
          title: `Reset password of ${user.email}`,
          message:
            'The user will be logged out and will get an email with a link to set a new password.',
          confirmText: user.email,
          reversible: true,
        },
      })
      .closed.subscribe((confirmed) => {
        if (!confirmed) return;
        this.errorMessage.set('');
        this.successMessage.set('');
        this.resettingPasswordUserId.set(user.id);
        this.adminUserService.resetPassword(user.id).subscribe({
          next: () => {
            this.resettingPasswordUserId.set(null);
            this.successMessage.set(`Password reset link sent to ${user.email}.`);
          },
          error: (err) => {
            this.resettingPasswordUserId.set(null);
            this.errorMessage.set(`Failed to reset password: ${err.error?.detail ?? err.message}`);
          },
        });
      });
  }

  private changeStatus(
    user: AdminUser,
    request: Observable<AdminUser>,
    doneVerb: string,
    actionVerb: string,
  ): void {
    this.errorMessage.set('');
    this.successMessage.set('');
    this.changingStatusUserId.set(user.id);
    request.subscribe({
      next: (changed) => {
        this.changingStatusUserId.set(null);
        this.successMessage.set(`Account ${changed.email} ${doneVerb}.`);
        this.reloadCount.update((count) => count + 1);
      },
      error: (err) => {
        this.changingStatusUserId.set(null);
        this.errorMessage.set(
          `Failed to ${actionVerb} account: ${err.error?.detail ?? err.message}`,
        );
      },
    });
  }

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
