package pl.sgorski.nethelt.webapi.notification.mapper;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import pl.sgorski.nethelt.webapi.notification.domain.Notification;
import pl.sgorski.nethelt.webapi.notification.domain.NotificationType;
import pl.sgorski.nethelt.webapi.utils.TestUserFactory;

public class NotificationMapperTests {

  private final NotificationMapper mapper = Mappers.getMapper(NotificationMapper.class);

  @Test
  void toResponse_shouldExposeWhatTheNotificationIsAbout() {
    var variables =
        Map.of("networkId", "5", "deviceId", "3", "taskId", "7", "conditionType", "AI_ANOMALY");

    var response = mapper.toResponse(notification(NotificationType.ALERT_FIRED, variables));

    assertEquals(NotificationType.ALERT_FIRED, response.type());
    assertEquals(5L, response.networkId());
    assertEquals(3L, response.deviceId());
    assertEquals(7L, response.taskId());
    assertEquals("AI_ANOMALY", response.conditionType());
  }

  @Test
  void toResponse_shouldLeaveIdsEmpty_whenVariablesAreMissing() {
    var response = mapper.toResponse(notification(NotificationType.WELCOME, Map.of()));

    assertNull(response.networkId());
    assertNull(response.deviceId());
    assertNull(response.taskId());
    assertNull(response.conditionType());
  }

  private static Notification notification(NotificationType type, Map<String, String> variables) {
    return new Notification(TestUserFactory.createLocalUser(), type, "Title", "Content", variables);
  }
}
