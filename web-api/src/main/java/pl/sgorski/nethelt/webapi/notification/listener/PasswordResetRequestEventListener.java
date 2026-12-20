package pl.sgorski.nethelt.webapi.notification.listener;

import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import pl.sgorski.nethelt.webapi.features.auth.dto.event.PasswordResetRequestEvent;
import pl.sgorski.nethelt.webapi.notification.domain.Notification;
import pl.sgorski.nethelt.webapi.notification.domain.NotificationChannel;
import pl.sgorski.nethelt.webapi.notification.domain.NotificationType;
import pl.sgorski.nethelt.webapi.notification.dto.command.NotificationCommand;
import pl.sgorski.nethelt.webapi.notification.service.NotificationDeliveryService;
import pl.sgorski.nethelt.webapi.notification.service.NotificationService;

@Slf4j
@Component
@RequiredArgsConstructor
public class PasswordResetRequestEventListener {

  private final NotificationService notificationService;
  private final NotificationDeliveryService notificationDeliveryService;

  @Async
  @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
  public void handle(PasswordResetRequestEvent event) {
    try {
      var notification = createNotification(event);
      notificationDeliveryService.send(notification, Set.of(NotificationChannel.EMAIL));
    } catch (Exception e) {
      log.error(
          "Failed to send password reset notification for user with ID {}: {}",
          event.userId(),
          e.getMessage(),
          e);
    }
  }

  private Notification createNotification(PasswordResetRequestEvent event) {
    var variables = Map.of("resetLink", event.resetLink());
    var command =
        event.requestedByAdmin()
            ? new NotificationCommand(
                event.userId(),
                NotificationType.ADMIN_PASSWORD_RESET,
                "[Nethelt] Your password was reset by an administrator",
                "An administrator reset your password. "
                    + "Use the link sent to your email to choose a new one.",
                variables)
            : new NotificationCommand(
                event.userId(),
                NotificationType.PASSWORD_RESET,
                "[Nethelt] Password Reset Request",
                "A link to reset your password has been sent to your email.",
                variables);
    return notificationService.create(command);
  }
}
