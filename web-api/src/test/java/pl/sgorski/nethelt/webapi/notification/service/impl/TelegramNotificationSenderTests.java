package pl.sgorski.nethelt.webapi.notification.service.impl;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.time.Duration;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import pl.sgorski.nethelt.webapi.exception.notification.NotificationDeliverySkippedException;
import pl.sgorski.nethelt.webapi.http.client.telegram.TelegramClient;
import pl.sgorski.nethelt.webapi.http.client.telegram.dto.request.SendMessageRequest;
import pl.sgorski.nethelt.webapi.notification.config.TelegramProperties;
import pl.sgorski.nethelt.webapi.notification.domain.Notification;
import pl.sgorski.nethelt.webapi.notification.domain.NotificationChannel;
import pl.sgorski.nethelt.webapi.notification.domain.TelegramLink;
import pl.sgorski.nethelt.webapi.notification.repository.TelegramLinkRepository;
import pl.sgorski.nethelt.webapi.utils.TestNotificationFactory;
import pl.sgorski.nethelt.webapi.utils.TestUserFactory;

@ExtendWith(MockitoExtension.class)
public class TelegramNotificationSenderTests {

  @Mock private TelegramClient telegramClient;
  @Mock private TelegramLinkRepository telegramLinkRepository;

  @Test
  void supports_shouldSupportOnlyTelegramChannel() {
    var sender = createSender("nethelt_bot");

    assertTrue(sender.supports(NotificationChannel.TELEGRAM));
    assertFalse(sender.supports(NotificationChannel.EMAIL));
  }

  @Test
  void send_shouldSendTitleAndContentToLinkedChat() {
    var notification = createNotification();
    var link = new TelegramLink(notification.getUser());
    link.completeLinking(555L);
    when(telegramLinkRepository.findByUserId(7L)).thenReturn(Optional.of(link));

    createSender("nethelt_bot").send(notification);

    verify(telegramClient)
        .sendMessage(
            new SendMessageRequest(
                555L, notification.getTitle() + "\n\n" + notification.getContent()));
  }

  @Test
  void send_shouldSkip_whenAccountIsNotLinked() {
    var notification = createNotification();
    when(telegramLinkRepository.findByUserId(7L)).thenReturn(Optional.empty());

    assertThrows(
        NotificationDeliverySkippedException.class,
        () -> createSender("nethelt_bot").send(notification));
    verify(telegramClient, never()).sendMessage(any());
  }

  @Test
  void send_shouldSkip_whenBotIsNotConfigured() {
    var notification = createNotification();

    assertThrows(
        NotificationDeliverySkippedException.class, () -> createSender("").send(notification));
    verifyNoInteractions(telegramClient, telegramLinkRepository);
  }

  private TelegramNotificationSender createSender(String botUsername) {
    return new TelegramNotificationSender(
        telegramClient,
        telegramLinkRepository,
        new TelegramProperties(botUsername, "secret", Duration.ofMinutes(15)));
  }

  private Notification createNotification() {
    var user = TestUserFactory.createLocalUser();
    ReflectionTestUtils.setField(user, "id", 7L);
    return TestNotificationFactory.createNotification(user);
  }
}
