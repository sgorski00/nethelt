package pl.sgorski.nethelt.webapi.benchmark;

record Result(Operation operation, String variant, Stats stats, Stats baseline) {

  double meanChange() {
    return change(stats.meanMs(), baseline.meanMs());
  }

  double p50Change() {
    return change(stats.p50Ms(), baseline.p50Ms());
  }

  double p95Change() {
    return change(stats.p95Ms(), baseline.p95Ms());
  }

  private static double change(double value, double base) {
    return (value - base) / base * 100;
  }
}
