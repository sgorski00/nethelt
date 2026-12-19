export enum NotificationChannel {
  EMAIL = 'EMAIL',
  WEBSOCKET = 'WEBSOCKET',
  TELEGRAM = 'TELEGRAM',
}

export const NotificationChannelLabels: Record<NotificationChannel, string> = {
  [NotificationChannel.EMAIL]: 'Email',
  [NotificationChannel.WEBSOCKET]: 'Real-time notifications',
  [NotificationChannel.TELEGRAM]: 'Telegram',
};

export const ConfigurableNotificationChannels: NotificationChannel[] = [
  NotificationChannel.EMAIL,
  NotificationChannel.TELEGRAM,
];
