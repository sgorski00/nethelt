package pl.sgorski.nethelt.webapi.features.metrics.domain.series;

import java.time.Instant;

public record AiAnomalyPoint(Instant bucketStart, long anomalies) {}
