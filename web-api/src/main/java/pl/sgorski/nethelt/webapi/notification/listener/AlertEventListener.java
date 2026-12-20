package pl.sgorski.nethelt.webapi.notification.listener;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.Nullable;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import pl.sgorski.nethelt.webapi.features.alert_rule.domain.AlertConditionType;
import pl.sgorski.nethelt.webapi.features.alert_rule.dto.event.AlertFiredEvent;
import pl.sgorski.nethelt.webapi.features.alert_rule.dto.event.AlertResolvedEvent;
import pl.sgorski.nethelt.webapi.notification.domain.NotificationChannel;
import pl.sgorski.nethelt.webapi.notification.domain.NotificationType;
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
    var variables = variables(event.networkId(), event.networkName(), event.deviceName());
    variables.put("deviceId", String.valueOf(event.deviceId()));
    variables.put("taskId", String.valueOf(event.taskId()));
    variables.put("conditionType", event.conditionType().name());
    variables.put("condition", event.condition());
    if (event.value() != null) {
      variables.put("value", String.format("%.0f", event.value()));
    }
    send(
        new NotificationCommand(
            event.userId(),
            NotificationType.ALERT_FIRED,
            "[Nethelt] Alert: " + event.deviceName(),
            String.format(
                "Task #%d of device %s in network %s: %s%s.",
                event.taskId(),
                event.deviceName(),
                event.networkName(),
                event.condition(),
                formatValue(event.value())),
            variables),
        _ -> true);
  }

  @Async
  @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
  public void handle(AlertResolvedEvent event) {
    var variables = variables(event.networkId(), event.networkName(), event.deviceName());
    variables.put("deviceId", String.valueOf(event.deviceId()));
    variables.put("taskId", String.valueOf(event.taskId()));
    variables.put("conditionType", event.conditionType().name());
    variables.put("condition", event.condition());
    send(
        new NotificationCommand(
            event.userId(),
            NotificationType.ALERT_RESOLVED,
            "[Nethelt] Resolved: " + event.deviceName(),
            String.format(
                "Task #%d of device %s in network %s is back to normal (%s).",
                event.taskId(), event.deviceName(), event.networkName(), event.condition()),
            variables),
        resolvedChannels(event.conditionType()));
  }

  /** The end of an AI anomaly is only shown in the app, to send fewer messages. */
  private static Predicate<NotificationChannel> resolvedChannels(AlertConditionType conditionType) {
    return conditionType == AlertConditionType.AI_ANOMALY
        ? channel -> channel == NotificationChannel.WEBSOCKET
        : _ -> true;
  }

  private static Map<String, String> variables(
      Long networkId, String networkName, String deviceName) {
    var variables = new HashMap<String, String>();
    variables.put("networkId", String.valueOf(networkId));
    variables.put("networkName", networkName);
    variables.put("deviceName", deviceName);
    return variables;
  }

  private void send(NotificationCommand command, Predicate<NotificationChannel> isAllowed) {
    try {
      var channels =
          notificationPreferencesService.getEnabledChannels(command.userId()).stream()
              .filter(isAllowed)
              .collect(Collectors.toSet());
      var notification = notificationService.create(command);
      notificationDeliveryService.send(notification, channels);
      log.debug(
          "Alert notification {} sent for user with ID {} via channels: {}",
          command.title(),
          command.userId(),
          channels);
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
