package pl.sgorski.nethelt.webapi.features.alert_rule.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import pl.sgorski.nethelt.webapi.features.alert_rule.domain.AlertConditionType;
import pl.sgorski.nethelt.webapi.features.alert_rule.domain.AlertRule;
import pl.sgorski.nethelt.webapi.features.alert_rule.domain.AlertRuleParameters;
import pl.sgorski.nethelt.webapi.features.alert_rule.domain.ResultCounts;
import pl.sgorski.nethelt.webapi.features.alert_rule.repository.AlertConditionRepository;
import pl.sgorski.nethelt.webapi.features.monitoring_task.domain.AiSensitivity;
import pl.sgorski.nethelt.webapi.features.monitoring_task.domain.MonitoringTask;
import pl.sgorski.nethelt.webapi.features.monitoring_task.domain.TaskType;
import pl.sgorski.nethelt.webapi.utils.TestMonitoringTaskFactory;

@ExtendWith(MockitoExtension.class)
public class AlertConditionCheckerTests {

  private static final Instant NOW = Instant.parse("2026-12-12T10:00:00Z");

  @Mock private AlertConditionRepository alertConditionRepository;
  @InjectMocks private AlertConditionChecker alertConditionChecker;

  private MonitoringTask task;

  @BeforeEach
  void setUp() {
    task = TestMonitoringTaskFactory.createTask(TaskType.PING, Duration.ofSeconds(5));
    ReflectionTestUtils.setField(task, "id", 7L);
    ReflectionTestUtils.setField(task, "updatedAt", NOW.minus(Duration.ofDays(1)));
  }

  @Test
  void consecutiveFailures_shouldBreach_onlyWhenAllLatestFailed() {
    var rule = rule(AlertConditionType.CONSECUTIVE_FAILURES, 3, null, null);
    when(alertConditionRepository.findLatestSuccessFlags(7L, 3))
        .thenReturn(List.of(false, false, false), List.of(false, false, true));

    var breached = alertConditionChecker.check(rule, NOW);
    var notBreached = alertConditionChecker.check(rule, NOW);

    assertTrue(breached.breached());
    assertEquals(3.0, breached.value());
    assertFalse(notBreached.breached());
    assertEquals(2.0, notBreached.value());
  }

  @Test
  void responseTimeAbove_shouldCompareAverageOfLastMinutes() {
    var rule = rule(AlertConditionType.RESPONSE_TIME_ABOVE, null, 200.0, 5);
    when(alertConditionRepository.findAvgSuccessfulResponseTimeSince(7L, NOW.minusSeconds(300)))
        .thenReturn(250.0);

    var check = alertConditionChecker.check(rule, NOW);

    assertTrue(check.breached());
    assertEquals(250.0, check.value());
  }

  @Test
  void responseTimeAbove_shouldNotBreach_whenNoSuccessfulResults() {
    var rule = rule(AlertConditionType.RESPONSE_TIME_ABOVE, null, 200.0, 5);

    assertFalse(alertConditionChecker.check(rule, NOW).breached());
  }

  @Test
  void packetLossAbove_shouldCompareLossPercent() {
    var rule = rule(AlertConditionType.PACKET_LOSS_ABOVE, null, 20.0, 5);
    when(alertConditionRepository.countResultsSince(7L, NOW.minusSeconds(300)))
        .thenReturn(new ResultCounts(10L, 3L));

    var check = alertConditionChecker.check(rule, NOW);

    assertTrue(check.breached());
    assertEquals(30.0, check.value());
  }

  @Test
  void noDataFor_shouldBreach_whenLastResultIsOlderThanMinutes() {
    var rule = rule(AlertConditionType.NO_DATA_FOR, null, null, 5);
    when(alertConditionRepository.findLastExecutedAt(7L)).thenReturn(NOW.minusSeconds(6 * 60));

    var check = alertConditionChecker.check(rule, NOW);

    assertTrue(check.breached());
    assertEquals(6.0, check.value());
  }

  @Test
  void noSuccessFor_shouldCountFromTaskChange_whenTaskChangedAfterLastSuccess() {
    var rule = rule(AlertConditionType.NO_SUCCESS_FOR, null, null, 5);
    ReflectionTestUtils.setField(task, "updatedAt", NOW.minusSeconds(60));
    when(alertConditionRepository.findLastSuccessfulExecutedAt(7L))
        .thenReturn(NOW.minus(Duration.ofHours(1)));

    assertFalse(alertConditionChecker.check(rule, NOW).breached());
  }

  private AlertRule rule(
      AlertConditionType type, Integer count, Double threshold, Integer minutes) {
    return new AlertRule(task, type, new AlertRuleParameters(count, threshold, minutes));
  }

  @Test
  void aiAnomaly_shouldStayBreached_untilThirtyWindowsWithoutAnomaly() {
    task.enableAiAnalysis(AiSensitivity.MEDIUM);
    var rule = rule(AlertConditionType.AI_ANOMALY, null, null, null);
    when(alertConditionRepository.findLatestAiAnomalyFlags(7L, 30))
        .thenReturn(List.of(false, false, true), List.of(false, false), List.of());

    assertTrue(alertConditionChecker.check(rule, NOW).breached());
    assertFalse(alertConditionChecker.check(rule, NOW).breached());
    assertFalse(alertConditionChecker.check(rule, NOW).breached());
  }
}
