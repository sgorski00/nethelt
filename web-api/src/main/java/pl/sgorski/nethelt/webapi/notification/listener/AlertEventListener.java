package pl.sgorski.nethelt.webapi.notification.listener;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.Nullable;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import pl.sgorski.nethelt.webapi.features.alert_rule.dto.event.AlertFiredEvent;
import pl.sgorski.nethelt.webapi.features.alert_rule.dto.event.AlertResolvedEvent;
import pl.sgorski.nethelt.webapi.notification.dto.command.NotificationCommand;
import pl.sgorski.nethelt.webapi.notification.service.NotificationDeliveryService;
import pl.sgorski.nethelt.webapi.notification.service.NotificationPreferencesService;
import pl.sgorski.nethelt.webapi.notification.service.NotificationService;

@Slf4j
@Component
@RequiredArgsConstructor
public class AlertEventListener {

  private final NotificationPreferencesService notificationPreferencesService;
  private final NotificationService notificationService;
  private final NotificationDeliveryService notificationDeliveryService;

  @Async
  @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
  public void handle(AlertFiredEvent event) {
    var command =
        new NotificationCommand(
            event.userId(),
            "[Nethelt] Alert: " + event.deviceName(),
            String.format(
                "Task #%d of device %s in network %s: %s%s.",
                event.taskId(),
                event.deviceName(),
                event.networkName(),
                event.condition(),
                formatValue(event.value())));
    send(command);
  }

  @Async
  @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
  public void handle(AlertResolvedEvent event) {
    var command =
        new NotificationCommand(
            event.userId(),
            "[Nethelt] Resolved: " + event.deviceName(),
            String.format(
                "Task #%d of device %s in network %s is back to normal (%s).",
                event.taskId(), event.deviceName(), event.networkName(), event.condition()));
    send(command);
  }

  private void send(NotificationCommand command) {
    try {
      var preferences = notificationPreferencesService.getPreferences(command.userId());
      var notification = notificationService.create(command);
      notificationDeliveryService.send(notification, preferences.getEnabledChannels());
      log.debug(
          "Alert notification {} sent for user with ID {} via channels: {}",
          command.title(),
          command.userId(),
          preferences.getEnabledChannels());
    } catch (Exception e) {
      log.error(
          "Failed to send alert notification {} for user with ID {}: {}",
          command.title(),
          command.userId(),
          e.getMessage(),
          e);
    }
  }

  private static String formatValue(@Nullable Double value) {
    return value != null ? String.format(" (current value: %.0f)", value) : "";
  }
}
