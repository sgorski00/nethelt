package pl.sgorski.nethelt.webapi.features.ai_analysis.domain;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/** The same logic as {@code device_norm} in ai-model/src/ai_model/features.py */
public record DeviceNorm(double median, double spread, double lossRate, long historyMinutes) {

  private static final double MAD_TO_STDDEV = 1.4826;
  private static final double MIN_SPREAD_RATIO = 0.05;
  private static final double MIN_NORMAL_LOSS = 0.005;

  /** Outage windows are left out, otherwise days when the device was off would look normal. */
  public static Optional<DeviceNorm> from(List<PingWindow> history) {
    var usable = history.stream().filter(window -> !window.isOutage()).toList();
    if (usable.isEmpty()) {
      return Optional.empty();
    }
    var averages = usable.stream().mapToDouble(PingWindow::pingAvgMs).toArray();
    var median = median(averages);
    var spread =
        MAD_TO_STDDEV * median(Arrays.stream(averages).map(a -> Math.abs(a - median)).toArray());
    var pings = usable.stream().mapToLong(PingWindow::nPings).sum();
    var lost = pings - usable.stream().mapToLong(PingWindow::nSuccessful).sum();
    return Optional.of(
        new DeviceNorm(
            median,
            Math.max(spread, MIN_SPREAD_RATIO * median),
            Math.max((double) lost / pings, MIN_NORMAL_LOSS),
            usable.size()));
  }

  private static double median(double[] values) {
    var sorted = values.clone();
    Arrays.sort(sorted);
    var middle = sorted.length / 2;
    return sorted.length % 2 == 1 ? sorted[middle] : (sorted[middle - 1] + sorted[middle]) / 2;
  }
}
