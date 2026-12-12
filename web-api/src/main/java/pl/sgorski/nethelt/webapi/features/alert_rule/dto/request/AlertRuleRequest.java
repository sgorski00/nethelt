package pl.sgorski.nethelt.webapi.features.alert_rule.dto.request;

import jakarta.validation.constraints.NotNull;
import org.jspecify.annotations.Nullable;
import pl.sgorski.nethelt.webapi.features.alert_rule.domain.AlertConditionType;

/** Parameters are checked against the condition type in the domain. */
public record AlertRuleRequest(
    @NotNull(message = "Condition type must be selected") AlertConditionType conditionType,
    @Nullable Integer count,
    @Nullable Double threshold,
    @Nullable Integer minutes) {}
