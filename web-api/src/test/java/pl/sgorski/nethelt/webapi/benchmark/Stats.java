package pl.sgorski.nethelt.webapi.benchmark;

import java.util.Arrays;

record Stats(int samples, double meanMs, double p50Ms, double p95Ms, double p99Ms) {

  static Stats of(long[] nanos) {
    var sorted = nanos.clone();
    Arrays.sort(sorted);
    var mean = Arrays.stream(sorted).average().orElseThrow();
    return new Stats(
        sorted.length,
        mean / 1e6,
        percentile(sorted, 50) / 1e6,
        percentile(sorted, 95) / 1e6,
        percentile(sorted, 99) / 1e6);
  }

  /** Nearest-rank percentile. */
  private static double percentile(long[] sorted, int percent) {
    var rank = (int) Math.ceil(percent / 100.0 * sorted.length);
    return sorted[Math.max(0, rank - 1)];
  }
}
