package pl.sgorski.nethelt.webapi.features.alert_rule.dto.response;

import java.time.Instant;
import org.jspecify.annotations.Nullable;
import pl.sgorski.nethelt.webapi.features.alert_rule.domain.AlertConditionType;
import pl.sgorski.nethelt.webapi.features.alert_rule.domain.AlertRuleState;

public record AlertRuleResponse(
    Long id,
    Long taskId,
    AlertConditionType conditionType,
    @Nullable Integer count,
    @Nullable Double threshold,
    @Nullable Integer minutes,
    boolean isEnabled,
    AlertRuleState state,
    Instant createdAt,
    Instant updatedAt) {}
