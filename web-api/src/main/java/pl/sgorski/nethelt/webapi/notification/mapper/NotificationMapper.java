package pl.sgorski.nethelt.webapi.notification.mapper;

import org.jspecify.annotations.Nullable;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import pl.sgorski.nethelt.webapi.notification.domain.Notification;
import pl.sgorski.nethelt.webapi.notification.domain.NotificationPreferences;
import pl.sgorski.nethelt.webapi.notification.dto.response.NotificationPreferencesResponse;
import pl.sgorski.nethelt.webapi.notification.dto.response.NotificationResponse;

@Mapper(componentModel = "spring")
public interface NotificationMapper {

  @Mapping(target = "userId", source = "user.id")
  NotificationPreferencesResponse toResponse(NotificationPreferences preferences);

  @Mapping(target = "networkId", expression = "java(id(notification, \"networkId\"))")
  @Mapping(target = "deviceId", expression = "java(id(notification, \"deviceId\"))")
  @Mapping(target = "taskId", expression = "java(id(notification, \"taskId\"))")
  @Mapping(
      target = "conditionType",
      expression = "java(notification.getVariables().get(\"conditionType\"))")
  NotificationResponse toResponse(Notification notification);

  default @Nullable Long id(Notification notification, String variable) {
    var value = notification.getVariables().get(variable);
    return value != null ? Long.valueOf(value) : null;
  }
}
