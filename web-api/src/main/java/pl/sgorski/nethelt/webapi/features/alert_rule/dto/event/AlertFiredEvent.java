package pl.sgorski.nethelt.webapi.features.alert_rule.dto.event;

import org.jspecify.annotations.Nullable;
import pl.sgorski.nethelt.webapi.features.alert_rule.domain.AlertConditionType;

public record AlertFiredEvent(
    Long userId,
    Long networkId,
    String networkName,
    Long deviceId,
    String deviceName,
    Long taskId,
    AlertConditionType conditionType,
    String condition,
    @Nullable Double value) {}
