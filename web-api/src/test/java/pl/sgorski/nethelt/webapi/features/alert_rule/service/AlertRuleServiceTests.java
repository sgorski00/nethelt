package pl.sgorski.nethelt.webapi.features.alert_rule.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.time.Duration;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pl.sgorski.nethelt.webapi.exception.domain.alert_rule.AlertRuleAlreadyExistsException;
import pl.sgorski.nethelt.webapi.exception.domain.alert_rule.AlertRuleNotFoundException;
import pl.sgorski.nethelt.webapi.exception.domain.monitoring_task.MonitoringTaskNotFoundException;
import pl.sgorski.nethelt.webapi.features.alert_rule.domain.AlertConditionType;
import pl.sgorski.nethelt.webapi.features.alert_rule.domain.AlertRule;
import pl.sgorski.nethelt.webapi.features.alert_rule.domain.AlertRuleParameters;
import pl.sgorski.nethelt.webapi.features.alert_rule.dto.command.AlertRuleCommand;
import pl.sgorski.nethelt.webapi.features.alert_rule.repository.AlertRuleRepository;
import pl.sgorski.nethelt.webapi.features.monitoring_task.domain.AiSensitivity;
import pl.sgorski.nethelt.webapi.features.monitoring_task.domain.MonitoringTask;
import pl.sgorski.nethelt.webapi.features.monitoring_task.domain.TaskType;
import pl.sgorski.nethelt.webapi.features.monitoring_task.service.MonitoringTaskService;
import pl.sgorski.nethelt.webapi.utils.TestMonitoringTaskFactory;

@ExtendWith(MockitoExtension.class)
public class AlertRuleServiceTests {

  @Mock private AlertRuleRepository alertRuleRepository;
  @Mock private MonitoringTaskService monitoringTaskService;
  @InjectMocks private AlertRuleService alertRuleService;

  private MonitoringTask task;

  @BeforeEach
  void setUp() {
    task = TestMonitoringTaskFactory.createTask(TaskType.PING, Duration.ofSeconds(10));
  }

  @Test
  void createAlertRule_shouldSaveRuleOfTask() {
    when(monitoringTaskService.getMonitoringTask(1L, 2L, 3L)).thenReturn(task);
    when(alertRuleRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
    var command =
        new AlertRuleCommand(
            AlertConditionType.NO_SUCCESS_FOR, new AlertRuleParameters(null, null, 5));

    var result = alertRuleService.createAlertRule(1L, 2L, 3L, command);

    assertSame(task, result.getTask());
    assertEquals(AlertConditionType.NO_SUCCESS_FOR, result.getConditionType());
    assertEquals(5, result.getMinutes());
  }

  @Test
  void createAlertRule_shouldThrowException_whenTaskNotFound() {
    when(monitoringTaskService.getMonitoringTask(1L, 2L, 3L))
        .thenThrow(new MonitoringTaskNotFoundException());
    var command =
        new AlertRuleCommand(
            AlertConditionType.NO_SUCCESS_FOR, new AlertRuleParameters(null, null, 5));

    assertThrows(
        MonitoringTaskNotFoundException.class,
        () -> alertRuleService.createAlertRule(1L, 2L, 3L, command));
    verify(alertRuleRepository, never()).save(any());
  }

  @Test
  void getAlertRule_shouldThrowException_whenRuleNotInTask() {
    when(monitoringTaskService.getMonitoringTask(1L, 2L, 3L)).thenReturn(task);
    when(alertRuleRepository.findByTaskAndId(task, 4L)).thenReturn(Optional.empty());

    assertThrows(
        AlertRuleNotFoundException.class, () -> alertRuleService.getAlertRule(1L, 2L, 3L, 4L));
  }

  @Test
  void updateAlertRule_shouldUpdateRule() {
    var rule = ruleOfTask();
    var command =
        new AlertRuleCommand(
            AlertConditionType.RESPONSE_TIME_ABOVE, new AlertRuleParameters(null, 300.0, 10));

    var result = alertRuleService.updateAlertRule(1L, 2L, 3L, 4L, command);

    assertSame(rule, result);
    assertEquals(AlertConditionType.RESPONSE_TIME_ABOVE, rule.getConditionType());
    assertEquals(300.0, rule.getThreshold());
  }

  @Test
  void disableAlertRule_shouldDisableRule() {
    var rule = ruleOfTask();

    alertRuleService.disableAlertRule(1L, 2L, 3L, 4L);

    assertFalse(rule.isEnabled());
  }

  @Test
  void deleteAlertRule_shouldDeleteRule() {
    var rule = ruleOfTask();

    alertRuleService.deleteAlertRule(1L, 2L, 3L, 4L);

    verify(alertRuleRepository).delete(rule);
  }

  private AlertRule ruleOfTask() {
    var rule =
        new AlertRule(
            task, AlertConditionType.CONSECUTIVE_FAILURES, new AlertRuleParameters(3, null, null));
    when(monitoringTaskService.getMonitoringTask(1L, 2L, 3L)).thenReturn(task);
    when(alertRuleRepository.findByTaskAndId(task, 4L)).thenReturn(Optional.of(rule));
    return rule;
  }

  @Test
  void createAlertRule_shouldThrowException_whenSameRuleExists() {
    when(monitoringTaskService.getMonitoringTask(1L, 2L, 3L)).thenReturn(task);
    when(alertRuleRepository.existsSameAs(any())).thenReturn(true);
    var command =
        new AlertRuleCommand(
            AlertConditionType.NO_SUCCESS_FOR, new AlertRuleParameters(null, null, 5));

    assertThrows(
        AlertRuleAlreadyExistsException.class,
        () -> alertRuleService.createAlertRule(1L, 2L, 3L, command));
    verify(alertRuleRepository, never()).save(any());
  }

  @Test
  void updateAlertRule_shouldThrowException_whenSameRuleExists() {
    ruleOfTask();
    when(alertRuleRepository.existsSameAs(any())).thenReturn(true);
    var command =
        new AlertRuleCommand(
            AlertConditionType.NO_DATA_FOR, new AlertRuleParameters(null, null, 10));

    assertThrows(
        AlertRuleAlreadyExistsException.class,
        () -> alertRuleService.updateAlertRule(1L, 2L, 3L, 4L, command));
  }

  @Test
  void setAiAnomalyNotifications_shouldCreateRule_whenTaskHasNone() {
    task.enableAiAnalysis(AiSensitivity.MEDIUM);
    when(alertRuleRepository.findFirstByTaskIdAndConditionType(7L, AlertConditionType.AI_ANOMALY))
        .thenReturn(Optional.empty());
    when(monitoringTaskService.getMonitoringTask(7L)).thenReturn(task);
    when(alertRuleRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

    alertRuleService.setAiAnomalyNotifications(7L, true);

    verify(alertRuleRepository)
        .save(
            argThat(
                (AlertRule rule) ->
                    rule.getConditionType() == AlertConditionType.AI_ANOMALY && rule.isEnabled()));
  }

  @Test
  void setAiAnomalyNotifications_shouldDisableExistingRule() {
    task.enableAiAnalysis(AiSensitivity.MEDIUM);
    var rule =
        new AlertRule(
            task, AlertConditionType.AI_ANOMALY, new AlertRuleParameters(null, null, null));
    when(alertRuleRepository.findFirstByTaskIdAndConditionType(7L, AlertConditionType.AI_ANOMALY))
        .thenReturn(Optional.of(rule));

    alertRuleService.setAiAnomalyNotifications(7L, false);

    assertFalse(rule.isEnabled());
    verify(alertRuleRepository, never()).save(any());
  }
}
