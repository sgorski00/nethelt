package pl.sgorski.nethelt.webapi.features.metrics.dto.response.anomaly;

import java.time.Instant;
import org.jspecify.annotations.Nullable;

public record AiAnomalyResponse(
    Long deviceId, String deviceName, Long taskId, Instant windowStart, @Nullable Double score) {}
