package pl.sgorski.nethelt.webapi.features.alert_rule.dto.event;

public record AlertResolvedEvent(
    Long userId,
    Long networkId,
    String networkName,
    String deviceName,
    Long taskId,
    String condition) {}
