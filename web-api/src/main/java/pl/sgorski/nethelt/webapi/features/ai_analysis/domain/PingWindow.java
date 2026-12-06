package pl.sgorski.nethelt.webapi.features.ai_analysis.domain;

import java.time.Duration;
import java.time.Instant;
import org.jspecify.annotations.Nullable;

public record PingWindow(
    Instant windowStart, long nPings, long nSuccessful, @Nullable Double pingAvgMs) {

  public static final Duration LENGTH = Duration.ofMinutes(1);

  private static final double OUTAGE_LOSS = 0.8;

  public PingWindow(Long epochMinute, Long nPings, Long nSuccessful, @Nullable Double pingAvgMs) {
    this(Instant.EPOCH.plus(LENGTH.multipliedBy(epochMinute)), nPings, nSuccessful, pingAvgMs);
  }

  public double packetLoss() {
    return 1 - (double) nSuccessful / nPings;
  }

  public boolean isOutage() {
    return packetLoss() >= OUTAGE_LOSS;
  }
}
