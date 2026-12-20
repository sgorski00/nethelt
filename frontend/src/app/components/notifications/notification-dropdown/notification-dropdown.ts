import { Component, computed, ElementRef, inject, signal } from '@angular/core';
import { Dialog } from '@angular/cdk/dialog';
import { NotificationPreferencesDialog } from '../notification-preferences-dialog/notification-preferences-dialog';
import { NotificationService } from '../../../services/notification-service';
import { DatePipe } from '@angular/common';
import { combineLatest, finalize, switchMap } from 'rxjs';
import { takeUntilDestroyed, toObservable, toSignal } from '@angular/core/rxjs-interop';
import { WebSocketService } from '../../../services/websocket-service';
import { NotificationResponse } from '../../../models/notifications/notification-response';
import {
  NotificationTarget,
  notificationTarget,
} from '../../../models/notifications/notification-target';
import { Router } from '@angular/router';
import { NetworkService } from '../../../services/network-service';
import { NetworkContextService } from '../../../services/network-context-service';

@Component({
  selector: 'app-notification-dropdown',
  imports: [DatePipe],
  templateUrl: './notification-dropdown.html',
  styleUrl: './notification-dropdown.scss',
  host: {
    '(document:click)': 'closeOnOutsideClick($event)',
  },
})
export class NotificationDropdown {
  private readonly dialog = inject(Dialog);
  private readonly notificationService = inject(NotificationService);
  private readonly webSocketService = inject(WebSocketService);
  private readonly router = inject(Router);
  private readonly networkService = inject(NetworkService);
  private readonly networkContextService = inject(NetworkContextService);
  public readonly elementRef = inject(ElementRef);

  private readonly refresh = signal(0);
  private readonly currentPage = signal(0);
  public readonly showRead = signal(true);
  public readonly open = signal(false);
  public readonly notifications = computed(() => this.notificationsPage()?.content ?? []);

  public readonly unreadCount = toSignal(
    toObservable(this.refresh).pipe(switchMap(() => this.notificationService.getUnreadCount())),
    { initialValue: 0 },
  );
  private readonly notificationsPage = toSignal(
    combineLatest([
      toObservable(this.currentPage),
      toObservable(this.showRead),
      toObservable(this.refresh),
    ]).pipe(
      switchMap(([page, showRead]) => this.notificationService.getNotifications(page, showRead)),
    ),
    { initialValue: null },
  );
  public readonly hasNextPage = computed(() => !(this.notificationsPage()?.last ?? true));
  public readonly hasPreviousPage = computed(() => !(this.notificationsPage()?.first ?? true));

  constructor() {
    this.webSocketService
      .watch<NotificationResponse>('/user/queue/notifications')
      .pipe(takeUntilDestroyed())
      .subscribe(() => this.refresh.update((v) => v + 1));
  }

  openPreferencesDialog() {
    this.dialog.open(NotificationPreferencesDialog);
  }

  toggle() {
    this.open.update((value) => !value);
  }

  closeOnOutsideClick(event: MouseEvent) {
    const target = event.target as Node | null;
    if (!target || !this.elementRef.nativeElement.contains(target)) {
      this.open.set(false);
    }
  }

  nextPage() {
    this.currentPage.update((page) => page + 1);
    this.refresh.update((v) => v + 1);
  }

  previousPage() {
    this.currentPage.update((page) => page - 1);
    this.refresh.update((v) => v + 1);
  }

  changeFilter(showRead: boolean) {
    this.showRead.set(showRead);
    this.currentPage.set(0);
    this.refresh.update((v) => v + 1);
  }

  select(notification: NotificationResponse) {
    const target = notificationTarget(notification);
    if (target) this.open.set(false);
    this.notificationService
      .markAsRead(notification.id)
      .pipe(finalize(() => target && this.goTo(target, notification.networkId)))
      .subscribe(() => this.refresh.update((v) => v + 1));
  }

  private goTo(target: NotificationTarget, networkId: number | null) {
    const tree = this.router.createUrlTree([target.path], { queryParams: target.queryParams });
    const url = this.router.serializeUrl(tree);

    if (networkId !== null && networkId !== this.networkContextService.getActiveNetworkId()) {
      this.networkService.getNetwork(networkId).subscribe((network) => {
        this.networkContextService.setActiveNetwork(network);
        this.load(url); // pages read the active network only when they are loaded
      });
    } else if (this.router.url.split('?')[0] === target.path) {
      this.load(url); // the open page would not read the new filters
    } else {
      this.router.navigateByUrl(tree);
    }
  }

  private load(url: string) {
    window.location.assign(url);
  }
}
