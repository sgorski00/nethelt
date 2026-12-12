package pl.sgorski.nethelt.webapi.features.metrics.dto.response.series;

import java.time.Instant;

public record AiAnalysisPointResponse(Instant bucketStart, long analysed, long anomalies) {}
