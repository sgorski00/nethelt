package pl.sgorski.nethelt.webapi.features.metrics.domain.series;

import java.time.Instant;

public record AiAnalysisPoint(Instant bucketStart, long analysed, long anomalies) {}
