package pl.sgorski.nethelt.webapi.features.alert_rule.domain;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import pl.sgorski.nethelt.webapi.exception.domain.alert_rule.AlertRuleValidationFailedException;
import pl.sgorski.nethelt.webapi.features.monitoring_task.domain.AiSensitivity;
import pl.sgorski.nethelt.webapi.features.monitoring_task.domain.MonitoringTask;
import pl.sgorski.nethelt.webapi.features.monitoring_task.domain.TaskType;
import pl.sgorski.nethelt.webapi.utils.TestMonitoringTaskFactory;

public class AlertRuleTests {

  private final MonitoringTask ping =
      TestMonitoringTaskFactory.createTask(TaskType.PING, Duration.ofSeconds(10));

  @Test
  void constructor_shouldUseDefaultCount_whenConsecutiveFailuresWithoutCount() {
    var rule =
        new AlertRule(
            ping,
            AlertConditionType.CONSECUTIVE_FAILURES,
            new AlertRuleParameters(null, null, null));

    assertEquals(AlertRuleParameters.DEFAULT_CONSECUTIVE_FAILURES, rule.getCount());
    assertTrue(rule.isEnabled());
  }

  @Test
  void constructor_shouldKeepOnlyParametersOfConditionType() {
    var rule =
        new AlertRule(
            ping, AlertConditionType.RESPONSE_TIME_ABOVE, new AlertRuleParameters(5, 200.0, 10));

    assertNull(rule.getCount());
    assertEquals(200.0, rule.getThreshold());
    assertEquals(10, rule.getMinutes());
  }

  @ParameterizedTest
  @EnumSource(
      value = AlertConditionType.class,
      names = {"NO_SUCCESS_FOR", "NO_DATA_FOR"})
  void constructor_shouldRequireOnlyMinutes_whenNoResultCondition(AlertConditionType type) {
    var rule = new AlertRule(ping, type, new AlertRuleParameters(null, null, 5));

    assertEquals(5, rule.getMinutes());
    assertNull(rule.getThreshold());
  }

  @ParameterizedTest
  @CsvSource(
      nullValues = "null",
      value = {
        "CONSECUTIVE_FAILURES, 0, null, null",
        "CONSECUTIVE_FAILURES, 101, null, null",
        "RESPONSE_TIME_ABOVE, null, null, 5",
        "RESPONSE_TIME_ABOVE, null, 0, 5",
        "RESPONSE_TIME_ABOVE, null, 100, null",
        "PACKET_LOSS_ABOVE, null, 100, 5",
        "PACKET_LOSS_ABOVE, null, 10, 0",
        "NO_SUCCESS_FOR, null, null, null",
        "NO_DATA_FOR, null, null, 1441",
      })
  void constructor_shouldThrowException_whenParametersInvalid(
      AlertConditionType type, Integer count, Double threshold, Integer minutes) {
    var parameters = new AlertRuleParameters(count, threshold, minutes);

    assertThrows(
        AlertRuleValidationFailedException.class, () -> new AlertRule(ping, type, parameters));
  }

  @Test
  void constructor_shouldThrowException_whenPacketLossForNotPingTask() {
    var telnet = TestMonitoringTaskFactory.createTask(TaskType.TELNET, Duration.ofSeconds(10));

    assertThrows(
        AlertRuleValidationFailedException.class,
        () ->
            new AlertRule(
                telnet,
                AlertConditionType.PACKET_LOSS_ABOVE,
                new AlertRuleParameters(null, 10.0, 5)));
  }

  @Test
  void update_shouldChangeConditionTypeAndClearOldParameters() {
    var rule =
        new AlertRule(
            ping, AlertConditionType.PACKET_LOSS_ABOVE, new AlertRuleParameters(null, 20.0, 5));

    rule.update(AlertConditionType.CONSECUTIVE_FAILURES, new AlertRuleParameters(4, null, null));

    assertEquals(AlertConditionType.CONSECUTIVE_FAILURES, rule.getConditionType());
    assertEquals(4, rule.getCount());
    assertNull(rule.getThreshold());
    assertNull(rule.getMinutes());
  }

  @Test
  void disableAndEnable_shouldToggleRule() {
    var rule =
        new AlertRule(ping, AlertConditionType.NO_DATA_FOR, new AlertRuleParameters(null, null, 5));

    rule.disable();
    assertFalse(rule.isEnabled());
    rule.enable();

    assertTrue(rule.isEnabled());
  }

  @Test
  void fireAndResolve_shouldReportOnlyStateChanges() {
    var rule =
        new AlertRule(ping, AlertConditionType.NO_DATA_FOR, new AlertRuleParameters(null, null, 5));

    assertTrue(rule.fire());
    assertFalse(rule.fire());
    assertEquals(AlertRuleState.FIRING, rule.getState());
    assertTrue(rule.resolve());
    assertFalse(rule.resolve());
    assertEquals(AlertRuleState.OK, rule.getState());
  }

  @Test
  void isActive_shouldBeFalse_whenTaskDisabled() {
    var rule =
        new AlertRule(ping, AlertConditionType.NO_DATA_FOR, new AlertRuleParameters(null, null, 5));

    ping.disable();

    assertFalse(rule.isActive());
  }

  @Test
  void describe_shouldDescribeCondition() {
    var rule =
        new AlertRule(
            ping, AlertConditionType.RESPONSE_TIME_ABOVE, new AlertRuleParameters(null, 200.0, 5));

    assertEquals("average response time above 200 ms in the last 5 min", rule.describe());
  }

  @Test
  void constructor_shouldThrowException_whenAiAnomalyWithoutAiAnalysis() {
    assertThrows(
        AlertRuleValidationFailedException.class,
        () ->
            new AlertRule(
                ping, AlertConditionType.AI_ANOMALY, new AlertRuleParameters(null, null, null)));
  }

  @Test
  void constructor_shouldIgnoreParameters_whenAiAnomaly() {
    ping.enableAiAnalysis(AiSensitivity.MEDIUM);

    var rule =
        new AlertRule(ping, AlertConditionType.AI_ANOMALY, new AlertRuleParameters(5, 10.0, 5));

    assertNull(rule.getCount());
    assertNull(rule.getMinutes());
    assertEquals("anomaly found by AI", rule.describe());
  }

  @Test
  void isActive_shouldBeFalse_whenAiAnalysisTurnedOffForAiRule() {
    ping.enableAiAnalysis(AiSensitivity.MEDIUM);
    var rule =
        new AlertRule(ping, AlertConditionType.AI_ANOMALY, new AlertRuleParameters(3, null, null));

    ping.disableAiAnalysis();

    assertFalse(rule.isActive());
  }
}
