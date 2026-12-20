package pl.sgorski.nethelt.webapi.notification.listener;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pl.sgorski.nethelt.webapi.features.alert_rule.domain.AlertConditionType;
import pl.sgorski.nethelt.webapi.features.alert_rule.dto.event.AlertFiredEvent;
import pl.sgorski.nethelt.webapi.features.alert_rule.dto.event.AlertResolvedEvent;
import pl.sgorski.nethelt.webapi.notification.domain.NotificationChannel;
import pl.sgorski.nethelt.webapi.notification.service.NotificationDeliveryService;
import pl.sgorski.nethelt.webapi.notification.service.NotificationPreferencesService;
import pl.sgorski.nethelt.webapi.notification.service.NotificationService;

@ExtendWith(MockitoExtension.class)
public class AlertEventListenerTests {

  private static final Set<NotificationChannel> ALL_CHANNELS = Set.of(NotificationChannel.values());

  @Mock private NotificationPreferencesService notificationPreferencesService;
  @Mock private NotificationService notificationService;
  @Mock private NotificationDeliveryService notificationDeliveryService;
  @InjectMocks private AlertEventListener alertEventListener;

  @Test
  void handle_shouldSendFiredAiAlertViaAllEnabledChannels() {
    when(notificationPreferencesService.getEnabledChannels(1L)).thenReturn(ALL_CHANNELS);

    alertEventListener.handle(
        new AlertFiredEvent(
            1L,
            5L,
            "Home",
            3L,
            "Router",
            7L,
            AlertConditionType.AI_ANOMALY,
            "anomaly found by AI",
            null));

    verify(notificationDeliveryService).send(any(), eq(ALL_CHANNELS));
  }

  @Test
  void handle_shouldSendResolvedAiAlertOnlyInApp() {
    when(notificationPreferencesService.getEnabledChannels(1L)).thenReturn(ALL_CHANNELS);

    alertEventListener.handle(resolved(AlertConditionType.AI_ANOMALY));

    verify(notificationDeliveryService).send(any(), eq(Set.of(NotificationChannel.WEBSOCKET)));
  }

  @Test
  void handle_shouldSendOtherResolvedAlertViaAllEnabledChannels() {
    when(notificationPreferencesService.getEnabledChannels(1L)).thenReturn(ALL_CHANNELS);

    alertEventListener.handle(resolved(AlertConditionType.CONSECUTIVE_FAILURES));

    verify(notificationDeliveryService).send(any(), eq(ALL_CHANNELS));
  }

  private static AlertResolvedEvent resolved(AlertConditionType conditionType) {
    return new AlertResolvedEvent(1L, 5L, "Home", 3L, "Router", 7L, conditionType, "condition");
  }
}
