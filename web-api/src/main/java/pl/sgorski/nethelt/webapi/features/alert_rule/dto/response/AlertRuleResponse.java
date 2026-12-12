package pl.sgorski.nethelt.webapi.features.alert_rule.dto.response;

import java.time.Instant;
import org.jspecify.annotations.Nullable;
import pl.sgorski.nethelt.webapi.features.alert_rule.domain.AlertConditionType;

public record AlertRuleResponse(
    Long id,
    Long taskId,
    AlertConditionType conditionType,
    @Nullable Integer count,
    @Nullable Double threshold,
    @Nullable Integer minutes,
    boolean isEnabled,
    Instant createdAt,
    Instant updatedAt) {}
