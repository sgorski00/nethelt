package pl.sgorski.nethelt.webapi.features.metrics.domain.anomaly;

import java.time.Instant;
import org.jspecify.annotations.Nullable;

public record AiAnomaly(
    Long deviceId, String deviceName, Long taskId, Instant windowStart, @Nullable Double score) {}
