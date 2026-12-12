package pl.sgorski.nethelt.webapi.features.alert_rule.dto.response;

import java.time.Instant;
import org.jspecify.annotations.Nullable;
import pl.sgorski.nethelt.webapi.features.monitoring_task.domain.TaskType;

public record AlertResponse(
    Long id,
    Long ruleId,
    Long deviceId,
    String deviceName,
    Long taskId,
    TaskType taskType,
    String condition,
    Instant firedAt,
    @Nullable Instant resolvedAt,
    @Nullable Double value) {}
