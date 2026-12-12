package pl.sgorski.nethelt.webapi.features.alert_rule.domain;

import org.jspecify.annotations.Nullable;

/** Parameters of a rule; which of them are used depends on the condition type. */
public record AlertRuleParameters(
    @Nullable Integer count, @Nullable Double threshold, @Nullable Integer minutes) {

  public static final int DEFAULT_CONSECUTIVE_FAILURES = 3;
}
