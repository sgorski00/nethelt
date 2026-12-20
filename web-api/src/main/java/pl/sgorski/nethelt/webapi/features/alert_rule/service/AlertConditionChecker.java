package pl.sgorski.nethelt.webapi.features.alert_rule.service;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;
import pl.sgorski.nethelt.webapi.features.alert_rule.domain.AlertCheck;
import pl.sgorski.nethelt.webapi.features.alert_rule.domain.AlertRule;
import pl.sgorski.nethelt.webapi.features.alert_rule.repository.AlertConditionRepository;

@Component
@RequiredArgsConstructor
public class AlertConditionChecker {

  /** An AI alert stays open until this many analysed minutes in a row have no anomaly. */
  private static final int AI_QUIET_WINDOWS = 30;

  private final AlertConditionRepository alertConditionRepository;

  public AlertCheck check(AlertRule rule, Instant now) {
    var taskId = rule.getTask().getId();
    return switch (rule.getConditionType()) {
      case CONSECUTIVE_FAILURES -> {
        var count = Objects.requireNonNull(rule.getCount());
        var latest = alertConditionRepository.findLatestSuccessFlags(taskId, count);
        var failures = latest.stream().takeWhile(success -> !success).count();
        yield new AlertCheck(failures >= count, (double) failures);
      }
      case RESPONSE_TIME_ABOVE -> {
        var avgMs =
            alertConditionRepository.findAvgSuccessfulResponseTimeSince(taskId, since(rule, now));
        yield new AlertCheck(
            avgMs != null && avgMs > Objects.requireNonNull(rule.getThreshold()), avgMs);
      }
      case PACKET_LOSS_ABOVE -> {
        var counts = alertConditionRepository.countResultsSince(taskId, since(rule, now));
        var loss = counts.lossPercent();
        yield new AlertCheck(
            counts.total() > 0 && loss > Objects.requireNonNull(rule.getThreshold()), loss);
      }
      case NO_SUCCESS_FOR ->
          silence(rule, alertConditionRepository.findLastSuccessfulExecutedAt(taskId), now);
      case NO_DATA_FOR -> silence(rule, alertConditionRepository.findLastExecutedAt(taskId), now);
      case AI_ANOMALY -> {
        var latest = alertConditionRepository.findLatestAiAnomalyFlags(taskId, AI_QUIET_WINDOWS);
        yield new AlertCheck(latest.contains(true), null);
      }
    };
  }

  private static Instant since(AlertRule rule, Instant now) {
    return now.minus(Duration.ofMinutes(Objects.requireNonNull(rule.getMinutes())));
  }

  private static AlertCheck silence(AlertRule rule, @Nullable Instant lastAt, Instant now) {
    var from = latest(lastAt, rule.getTask().getUpdatedAt());
    if (from == null) return new AlertCheck(false, null);
    var silentMinutes = Duration.between(from, now).toSeconds() / 60.0;
    return new AlertCheck(
        silentMinutes >= Objects.requireNonNull(rule.getMinutes()), Math.floor(silentMinutes));
  }

  private static @Nullable Instant latest(@Nullable Instant a, @Nullable Instant b) {
    if (a == null) return b;
    if (b == null) return a;
    return a.isAfter(b) ? a : b;
  }
}
