import { Component, inject, OnInit, signal } from '@angular/core';
import { NotificationService } from '../../../services/notification-service';
import { NotificationPreferencesResponse } from '../../../models/notifications/notification-preferences-response';
import { TelegramLinkResponse } from '../../../models/notifications/telegram-link-response';
import { DialogRef } from '@angular/cdk/dialog';
import {
  ConfigurableNotificationChannels,
  NotificationChannel,
  NotificationChannelLabels,
} from '../../../models/notifications/notification-channels';

@Component({
  selector: 'app-notification-preferences',
  imports: [],
  templateUrl: './notification-preferences-dialog.html',
  styleUrl: './notification-preferences-dialog.scss',
})
export class NotificationPreferencesDialog implements OnInit {
  private readonly notificationService = inject(NotificationService);
  private readonly dialogRef = inject(DialogRef<NotificationPreferencesResponse>, {
    optional: true,
  });
  protected readonly NotificationChannelLabels = NotificationChannelLabels;
  public readonly availableChannels = ConfigurableNotificationChannels;
  public readonly errorMessage = signal('');
  public readonly successMessage = signal('');
  public readonly preferences = signal<NotificationPreferencesResponse | null>(null);
  public readonly telegramLink = signal<TelegramLinkResponse | null>(null);
  public readonly telegramLinkingStarted = signal(false);
  protected readonly NotificationChannel = NotificationChannel;

  ngOnInit(): void {
    this.reloadPreferences();
    this.reloadTelegramLink();
  }

  closeDialog() {
    this.dialogRef?.close();
  }

  containsChannel(channel: NotificationChannel): boolean {
    return this.preferences()?.enabledChannels.includes(channel) ?? false;
  }

  onChannelChange(channel: NotificationChannel, event: Event): void {
    this.clearMessages();
    const checked = (event.target as HTMLInputElement).checked;

    if (checked) {
      this.notificationService.enableChannel(channel).subscribe({
        next: (preferences) => {
          this.preferences.set(preferences);
          this.successMessage.set(
            `Successfully enabled ${NotificationChannelLabels[channel]} notifications.`,
          );
        },
        error: (err) => this.setError(err.error.detail),
      });
    } else {
      this.notificationService.disableChannel(channel).subscribe({
        next: (preferences) => {
          this.preferences.set(preferences);
          this.successMessage.set(
            `Successfully disabled ${NotificationChannelLabels[channel]} notifications.`,
          );
        },
        error: (err) => this.setError(err.error.detail),
      });
    }
  }

  connectTelegram(): void {
    this.clearMessages();
    this.notificationService.startTelegramLinking().subscribe({
      next: (res) => {
        this.telegramLinkingStarted.set(true);
        window.open(res.deepLink, '_blank', 'noopener');
      },
      error: (err) => this.setError(err.error?.detail),
    });
  }

  disconnectTelegram(): void {
    this.clearMessages();
    this.notificationService.unlinkTelegram().subscribe({
      next: () => {
        this.telegramLinkingStarted.set(false);
        this.reloadTelegramLink();
        this.successMessage.set('Telegram account disconnected.');
      },
      error: (err) => this.setError(err.error?.detail),
    });
  }

  refreshTelegramLink(): void {
    this.reloadTelegramLink();
  }

  private reloadTelegramLink() {
    this.notificationService.getTelegramLink().subscribe((res) => {
      this.telegramLink.set(res);
      if (res.linked) {
        this.telegramLinkingStarted.set(false);
      }
    });
  }

  private clearMessages() {
    this.errorMessage.set('');
    this.successMessage.set('');
  }

  private reloadPreferences() {
    this.notificationService.getPreferences().subscribe((res) => this.preferences.set(res));
  }

  private setError(message: string | null) {
    this.errorMessage.set(message || 'An error occurred while updating preferences.');
  }
}
