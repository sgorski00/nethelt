package pl.sgorski.nethelt.webapi.features.alert_rule.domain;

public record ResultCounts(Long total, Long failed) {

  public double lossPercent() {
    return total > 0 ? failed * 100.0 / total : 0;
  }
}
