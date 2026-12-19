package pl.sgorski.nethelt.webapi.notification.service.impl;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pl.sgorski.nethelt.webapi.notification.domain.Notification;
import pl.sgorski.nethelt.webapi.notification.domain.NotificationChannel;
import pl.sgorski.nethelt.webapi.notification.infrastructure.mail.EmailMessage;
import pl.sgorski.nethelt.webapi.notification.infrastructure.mail.EmailSender;
import pl.sgorski.nethelt.webapi.notification.infrastructure.mail.EmailTemplateRenderer;
import pl.sgorski.nethelt.webapi.utils.TestUserFactory;

@ExtendWith(MockitoExtension.class)
public class EmailNotificationServiceTests {

  @Mock private EmailSender emailSender;
  @Mock private EmailTemplateRenderer templateRenderer;
  @InjectMocks private EmailNotificationSender emailNotificationSender;

  @Test
  void supports_shouldSupportEmailChannel() {
    var result = emailNotificationSender.supports(NotificationChannel.EMAIL);

    assertTrue(result);
  }

  @Test
  void supports_shouldNotSupportWebsocketChannel() {
    var result = emailNotificationSender.supports(NotificationChannel.WEBSOCKET);

    assertFalse(result);
  }

  @Test
  void send_shouldSendRenderedEmail() {
    var user = TestUserFactory.createLocalUser();
    var notification = new Notification(user, "Test Title", "Test Content");
    var email = new EmailMessage(user.getEmail(), "Test Title", "text", "<p>html</p>");
    when(templateRenderer.render(notification)).thenReturn(email);

    emailNotificationSender.send(notification);

    verify(emailSender).send(email);
  }
}
