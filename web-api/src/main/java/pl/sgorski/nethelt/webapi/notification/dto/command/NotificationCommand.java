package pl.sgorski.nethelt.webapi.notification.dto.command;

import java.util.Map;
import pl.sgorski.nethelt.webapi.notification.domain.NotificationType;

public record NotificationCommand(
    Long userId,
    NotificationType type,
    String title,
    String content,
    Map<String, String> variables) {}
