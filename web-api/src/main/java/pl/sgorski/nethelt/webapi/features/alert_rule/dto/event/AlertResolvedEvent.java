package pl.sgorski.nethelt.webapi.features.alert_rule.dto.event;

import pl.sgorski.nethelt.webapi.features.alert_rule.domain.AlertConditionType;

public record AlertResolvedEvent(
    Long userId,
    Long networkId,
    String networkName,
    Long deviceId,
    String deviceName,
    Long taskId,
    AlertConditionType conditionType,
    String condition) {}
