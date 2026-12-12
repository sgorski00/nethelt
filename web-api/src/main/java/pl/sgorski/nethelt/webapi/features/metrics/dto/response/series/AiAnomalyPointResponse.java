package pl.sgorski.nethelt.webapi.features.metrics.dto.response.series;

import java.time.Instant;

public record AiAnomalyPointResponse(Instant bucketStart, long anomalies) {}
