package pl.sgorski.nethelt.webapi.notification.listener;

import java.util.HashMap;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import pl.sgorski.nethelt.webapi.features.discovery.dto.event.DiscoveryScanStatusChangedEvent;
import pl.sgorski.nethelt.webapi.notification.domain.NotificationType;
import pl.sgorski.nethelt.webapi.notification.dto.command.NotificationCommand;
import pl.sgorski.nethelt.webapi.notification.service.NotificationDeliveryService;
import pl.sgorski.nethelt.webapi.notification.service.NotificationPreferencesService;
import pl.sgorski.nethelt.webapi.notification.service.NotificationService;

@Slf4j
@Component
@RequiredArgsConstructor
public class DiscoveryScanEventListener {

  private final NotificationPreferencesService notificationPreferencesService;
  private final NotificationService notificationService;
  private final NotificationDeliveryService notificationDeliveryService;

  @Async
  @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
  public void handle(DiscoveryScanStatusChangedEvent event) {
    switch (event.status()) {
      case COMPLETED ->
          send(
              event,
              NotificationType.SCAN_FINISHED,
              "[Nethelt] Network scan finished",
              String.format(
                  "Scan of network %s has finished. Found devices: %d.",
                  event.networkName(), event.resultCount()));
      case FAILED ->
          send(
              event,
              NotificationType.SCAN_FAILED,
              "[Nethelt] Network scan failed",
              String.format("Scan of network %s has failed.", event.networkName()));
      case TIMED_OUT ->
          send(
              event,
              NotificationType.SCAN_TIMED_OUT,
              "[Nethelt] Network scan timed out",
              String.format("Scan of network %s did not finish in time.", event.networkName()));
      case PENDING, RUNNING -> {}
    }
  }

  private void send(
      DiscoveryScanStatusChangedEvent event, NotificationType type, String title, String content) {
    var variables = new HashMap<String, String>();
    variables.put("networkId", String.valueOf(event.networkId()));
    variables.put("networkName", event.networkName());
    variables.put("resultCount", String.valueOf(event.resultCount()));
    if (event.failureReason() != null) {
      variables.put("failureReason", event.failureReason());
    }
    send(new NotificationCommand(event.userId(), type, title, content, variables));
  }

  private void send(NotificationCommand command) {
    try {
      var channels = notificationPreferencesService.getEnabledChannels(command.userId());
      var notification = notificationService.create(command);
      notificationDeliveryService.send(notification, channels);
      log.debug(
          "Discovery scan notification {} sent for user with ID {} via channels: {}",
          command.title(),
          command.userId(),
          channels);
    } catch (Exception e) {
      log.error(
          "Failed to send discovery scan notification {} for user with ID {}: {}",
          command.title(),
          command.userId(),
          e.getMessage(),
          e);
    }
  }
}
