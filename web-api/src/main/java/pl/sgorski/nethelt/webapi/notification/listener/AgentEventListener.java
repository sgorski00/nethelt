package pl.sgorski.nethelt.webapi.notification.listener;

import java.time.Duration;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import pl.sgorski.nethelt.webapi.features.agent.domain.AgentStatus;
import pl.sgorski.nethelt.webapi.features.agent.dto.event.AgentOfflineEvent;
import pl.sgorski.nethelt.webapi.features.agent.dto.event.AgentOnlineEvent;
import pl.sgorski.nethelt.webapi.features.agent.dto.event.AgentStatusChangedEvent;
import pl.sgorski.nethelt.webapi.features.agent.dto.event.AgentTokenRenewedEvent;
import pl.sgorski.nethelt.webapi.notification.domain.NotificationType;
import pl.sgorski.nethelt.webapi.notification.dto.command.NotificationCommand;
import pl.sgorski.nethelt.webapi.notification.service.NotificationDeliveryService;
import pl.sgorski.nethelt.webapi.notification.service.NotificationPreferencesService;
import pl.sgorski.nethelt.webapi.notification.service.NotificationService;

@Slf4j
@Component
@RequiredArgsConstructor
public class AgentEventListener {

  private static final DateTimeFormatter LAST_HEARTBEAT_FORMAT =
      DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm 'UTC'").withZone(ZoneOffset.UTC);

  private final NotificationPreferencesService notificationPreferencesService;
  private final NotificationService notificationService;
  private final NotificationDeliveryService notificationDeliveryService;

  @Async
  @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
  public void handle(AgentStatusChangedEvent event) {
    var disabled = event.status() == AgentStatus.DISABLED;
    send(
        command(
            event.userId(),
            disabled ? NotificationType.AGENT_DISABLED : NotificationType.AGENT_ACTIVATED,
            disabled ? "[Nethelt] Agent disabled" : "[Nethelt] Agent activated",
            String.format(
                "Agent %s in network %s has been %s.",
                event.agentName(), event.networkName(), disabled ? "disabled" : "activated"),
            event.networkId(),
            event.networkName(),
            event.agentName()));
  }

  @Async
  @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
  public void handle(AgentTokenRenewedEvent event) {
    send(
        command(
            event.userId(),
            NotificationType.AGENT_TOKEN_RENEWED,
            "[Nethelt] Agent token regenerated",
            String.format(
                "The token of agent %s in network %s has been regenerated.",
                event.agentName(), event.networkName()),
            event.networkId(),
            event.networkName(),
            event.agentName()));
  }

  @Async
  @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
  public void handle(AgentOfflineEvent event) {
    var maxUnavailability = format(event.maxUnavailabilityTime());
    var command =
        command(
            event.userId(),
            NotificationType.AGENT_OFFLINE,
            "[Nethelt] Agent offline",
            String.format(
                "Agent %s in network %s has not sent a heartbeat for more than %s.",
                event.agentName(), event.networkName(), maxUnavailability),
            event.networkId(),
            event.networkName(),
            event.agentName());
    var variables = new HashMap<>(command.variables());
    variables.put("maxUnavailability", maxUnavailability);
    if (event.lastHeartbeatAt() != null) {
      variables.put("lastHeartbeatAt", LAST_HEARTBEAT_FORMAT.format(event.lastHeartbeatAt()));
    }
    send(
        new NotificationCommand(
            command.userId(), command.type(), command.title(), command.content(), variables));
  }

  @Async
  @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
  public void handle(AgentOnlineEvent event) {
    send(
        command(
            event.userId(),
            NotificationType.AGENT_ONLINE,
            "[Nethelt] Agent back online",
            String.format(
                "Agent %s in network %s is back online.", event.agentName(), event.networkName()),
            event.networkId(),
            event.networkName(),
            event.agentName()));
  }

  private static NotificationCommand command(
      Long userId,
      NotificationType type,
      String title,
      String content,
      Long networkId,
      String networkName,
      String agentName) {
    return new NotificationCommand(
        userId,
        type,
        title,
        content,
        Map.of(
            "networkId", String.valueOf(networkId),
            "networkName", networkName,
            "agentName", agentName));
  }

  private void send(NotificationCommand command) {
    try {
      var channels = notificationPreferencesService.getEnabledChannels(command.userId());
      var notification = notificationService.create(command);
      notificationDeliveryService.send(notification, channels);
      log.debug(
          "Agent notification {} sent for user with ID {} via channels: {}",
          command.title(),
          command.userId(),
          channels);
    } catch (Exception e) {
      log.error(
          "Failed to send agent notification {} for user with ID {}: {}",
          command.title(),
          command.userId(),
          e.getMessage(),
          e);
    }
  }

  private String format(Duration duration) {
    var seconds = duration.toSeconds();
    return seconds % 60 == 0 ? (seconds / 60) + " min" : seconds + " s";
  }
}
