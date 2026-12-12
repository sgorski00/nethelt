package pl.sgorski.nethelt.webapi.features.alert_rule.domain;

import org.jspecify.annotations.Nullable;

public record AlertCheck(boolean breached, @Nullable Double value) {}
