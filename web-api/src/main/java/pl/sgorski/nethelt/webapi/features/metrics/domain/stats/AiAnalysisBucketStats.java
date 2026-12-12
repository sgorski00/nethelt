package pl.sgorski.nethelt.webapi.features.metrics.domain.stats;

/** AI analysis windows that started in one time bucket, numbered from the epoch. */
public record AiAnalysisBucketStats(Long bucket, Long analysed, Long anomalies) {}
