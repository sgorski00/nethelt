package pl.sgorski.nethelt.webapi.notification.dto.response;

import java.time.Instant;
import org.jspecify.annotations.Nullable;
import pl.sgorski.nethelt.webapi.notification.domain.NotificationType;

public record NotificationResponse(
    Long id,
    NotificationType type,
    String title,
    String content,
    @Nullable Long networkId,
    @Nullable Long deviceId,
    @Nullable Long taskId,
    @Nullable String conditionType,
    Instant createdAt,
    @Nullable Instant readAt) {}
