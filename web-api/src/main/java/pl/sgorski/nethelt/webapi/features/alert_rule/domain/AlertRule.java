package pl.sgorski.nethelt.webapi.features.alert_rule.domain;

import jakarta.persistence.*;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import org.jspecify.annotations.Nullable;
import pl.sgorski.nethelt.webapi.exception.domain.alert_rule.AlertRuleValidationFailedException;
import pl.sgorski.nethelt.webapi.features.monitoring_task.domain.MonitoringTask;
import pl.sgorski.nethelt.webapi.features.monitoring_task.domain.TaskType;

@Entity
@Getter
@Table(name = "alert_rules")
@EqualsAndHashCode(exclude = "task")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AlertRule {

  static final int MAX_COUNT = 100;
  static final int MAX_MINUTES = 24 * 60;

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "task_id", nullable = false)
  private MonitoringTask task;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private AlertConditionType conditionType;

  @Column @Nullable private Integer count;

  @Column @Nullable private Double threshold;

  @Column @Nullable private Integer minutes;

  @Column(nullable = false)
  private boolean isEnabled = true;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private AlertRuleState state = AlertRuleState.OK;

  @CreationTimestamp
  @Column(nullable = false)
  private Instant createdAt;

  @UpdateTimestamp
  @Column(nullable = false)
  private Instant updatedAt;

  public AlertRule(
      MonitoringTask task, AlertConditionType conditionType, AlertRuleParameters parameters) {
    this.task = task;
    update(conditionType, parameters);
  }

  /** Keeps only the parameters used by the condition type, the rest is cleared. */
  public void update(AlertConditionType conditionType, AlertRuleParameters parameters) {
    if (conditionType == AlertConditionType.PACKET_LOSS_ABOVE && task.getType() != TaskType.PING) {
      throw new AlertRuleValidationFailedException("packet loss is available only for PING tasks");
    }
    if (conditionType == AlertConditionType.AI_ANOMALY && !task.isAiAnalysisEnabled()) {
      throw new AlertRuleValidationFailedException(
          "AI anomaly rules need AI analysis enabled for the task");
    }
    this.conditionType = conditionType;
    this.count = null;
    this.threshold = null;
    this.minutes = null;
    switch (conditionType) {
      case CONSECUTIVE_FAILURES ->
          this.count =
              requireInRange(
                  "count",
                  parameters.count() != null
                      ? parameters.count()
                      : AlertRuleParameters.DEFAULT_CONSECUTIVE_FAILURES,
                  1,
                  MAX_COUNT);
      case RESPONSE_TIME_ABOVE -> {
        this.threshold = requirePositive("threshold", parameters.threshold());
        this.minutes = requireMinutes(parameters.minutes());
      }
      case PACKET_LOSS_ABOVE -> {
        this.threshold = requirePercent(parameters.threshold());
        this.minutes = requireMinutes(parameters.minutes());
      }
      case NO_SUCCESS_FOR, NO_DATA_FOR -> this.minutes = requireMinutes(parameters.minutes());
      case AI_ANOMALY -> {}
    }
  }

  public void enable() {
    this.isEnabled = true;
  }

  public void disable() {
    this.isEnabled = false;
  }

  public boolean isActive() {
    var hasData = conditionType != AlertConditionType.AI_ANOMALY || task.isAiAnalysisEnabled();
    return isEnabled && task.isEnabled() && hasData;
  }

  public boolean fire() {
    if (state == AlertRuleState.FIRING) return false;
    state = AlertRuleState.FIRING;
    return true;
  }

  public boolean resolve() {
    if (state == AlertRuleState.OK) return false;
    state = AlertRuleState.OK;
    return true;
  }

  public String describe() {
    return switch (conditionType) {
      case CONSECUTIVE_FAILURES -> count + " failed checks in a row";
      case RESPONSE_TIME_ABOVE ->
          "average response time above "
              + format(threshold)
              + " ms in the last "
              + minutes
              + " min";
      case PACKET_LOSS_ABOVE ->
          "packet loss above " + format(threshold) + " % in the last " + minutes + " min";
      case NO_SUCCESS_FOR -> "no successful check for " + minutes + " min";
      case NO_DATA_FOR -> "no results for " + minutes + " min";
      case AI_ANOMALY -> "anomaly found by AI";
    };
  }

  private static String format(@Nullable Double value) {
    return value != null && value % 1 == 0
        ? String.valueOf(value.longValue())
        : String.valueOf(value);
  }

  private static int requireMinutes(@Nullable Integer minutes) {
    return requireInRange("minutes", minutes, 1, MAX_MINUTES);
  }

  private static int requireInRange(String name, @Nullable Integer value, int min, int max) {
    if (value == null || value < min || value > max) {
      throw new AlertRuleValidationFailedException(
          name + " must be between " + min + " and " + max);
    }
    return value;
  }

  private static double requirePositive(String name, @Nullable Double value) {
    if (value == null || !(value > 0)) {
      throw new AlertRuleValidationFailedException(name + " must be greater than 0");
    }
    return value;
  }

  private static double requirePercent(@Nullable Double value) {
    if (value == null || !(value > 0 && value < 100)) {
      throw new AlertRuleValidationFailedException("threshold must be between 0 and 100 %");
    }
    return value;
  }
}
