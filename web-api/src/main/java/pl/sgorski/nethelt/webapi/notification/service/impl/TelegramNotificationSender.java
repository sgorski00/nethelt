package pl.sgorski.nethelt.webapi.notification.service.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import pl.sgorski.nethelt.webapi.exception.notification.NotificationDeliverySkippedException;
import pl.sgorski.nethelt.webapi.http.client.telegram.TelegramClient;
import pl.sgorski.nethelt.webapi.http.client.telegram.dto.request.SendMessageRequest;
import pl.sgorski.nethelt.webapi.notification.config.TelegramProperties;
import pl.sgorski.nethelt.webapi.notification.domain.Notification;
import pl.sgorski.nethelt.webapi.notification.domain.NotificationChannel;
import pl.sgorski.nethelt.webapi.notification.domain.TelegramLink;
import pl.sgorski.nethelt.webapi.notification.repository.TelegramLinkRepository;
import pl.sgorski.nethelt.webapi.notification.service.NotificationSender;

@Component
@RequiredArgsConstructor
public final class TelegramNotificationSender implements NotificationSender {

  private final TelegramClient telegramClient;
  private final TelegramLinkRepository telegramLinkRepository;
  private final TelegramProperties properties;

  @Override
  public boolean supports(NotificationChannel channel) {
    return channel == NotificationChannel.TELEGRAM;
  }

  @Override
  public void send(Notification notification) {
    if (!properties.isConfigured()) {
      throw new NotificationDeliverySkippedException("Telegram bot is not configured");
    }
    var chatId =
        telegramLinkRepository
            .findByUserId(notification.getUser().getId())
            .map(TelegramLink::getChatId)
            .orElseThrow(
                () -> new NotificationDeliverySkippedException("Telegram account is not linked"));
    telegramClient.sendMessage(
        new SendMessageRequest(
            chatId, notification.getTitle() + "\n\n" + notification.getContent()));
  }
}
