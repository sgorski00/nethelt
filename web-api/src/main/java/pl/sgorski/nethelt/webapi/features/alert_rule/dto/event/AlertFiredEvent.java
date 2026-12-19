package pl.sgorski.nethelt.webapi.features.alert_rule.dto.event;

import org.jspecify.annotations.Nullable;

public record AlertFiredEvent(
    Long userId,
    Long networkId,
    String networkName,
    String deviceName,
    Long taskId,
    String condition,
    @Nullable Double value) {}
