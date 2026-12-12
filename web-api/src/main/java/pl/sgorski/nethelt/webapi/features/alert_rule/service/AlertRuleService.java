package pl.sgorski.nethelt.webapi.features.alert_rule.service;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.sgorski.nethelt.webapi.exception.domain.alert_rule.AlertRuleAlreadyExistsException;
import pl.sgorski.nethelt.webapi.exception.domain.alert_rule.AlertRuleNotFoundException;
import pl.sgorski.nethelt.webapi.features.alert_rule.domain.AlertConditionType;
import pl.sgorski.nethelt.webapi.features.alert_rule.domain.AlertRule;
import pl.sgorski.nethelt.webapi.features.alert_rule.domain.AlertRuleParameters;
import pl.sgorski.nethelt.webapi.features.alert_rule.dto.command.AlertRuleCommand;
import pl.sgorski.nethelt.webapi.features.alert_rule.repository.AlertRuleRepository;
import pl.sgorski.nethelt.webapi.features.monitoring_task.service.MonitoringTaskService;

@Service
@RequiredArgsConstructor
public class AlertRuleService {

  private final AlertRuleRepository alertRuleRepository;
  private final MonitoringTaskService monitoringTaskService;

  public List<AlertRule> getAlertRules(Long networkId, Long deviceId, Long taskId) {
    var task = monitoringTaskService.getMonitoringTask(networkId, deviceId, taskId);
    return alertRuleRepository.findAllByTaskOrderById(task);
  }

  public AlertRule getAlertRule(Long networkId, Long deviceId, Long taskId, Long alertRuleId) {
    var task = monitoringTaskService.getMonitoringTask(networkId, deviceId, taskId);
    return alertRuleRepository
        .findByTaskAndId(task, alertRuleId)
        .orElseThrow(AlertRuleNotFoundException::new);
  }

  @Transactional
  public AlertRule createAlertRule(
      Long networkId, Long deviceId, Long taskId, AlertRuleCommand command) {
    var task = monitoringTaskService.getMonitoringTask(networkId, deviceId, taskId);
    var alertRule = new AlertRule(task, command.conditionType(), command.parameters());
    requireUnique(alertRule);
    return alertRuleRepository.save(alertRule);
  }

  @Transactional
  public AlertRule updateAlertRule(
      Long networkId, Long deviceId, Long taskId, Long alertRuleId, AlertRuleCommand command) {
    var alertRule = getAlertRule(networkId, deviceId, taskId, alertRuleId);
    alertRule.update(command.conditionType(), command.parameters());
    requireUnique(alertRule);
    return alertRule;
  }

  @Transactional
  public void setAiAnomalyNotifications(Long taskId, boolean enabled) {
    var rule =
        alertRuleRepository
            .findFirstByTaskIdAndConditionType(taskId, AlertConditionType.AI_ANOMALY)
            .orElseGet(
                () ->
                    alertRuleRepository.save(
                        new AlertRule(
                            monitoringTaskService.getMonitoringTask(taskId),
                            AlertConditionType.AI_ANOMALY,
                            new AlertRuleParameters(null, null, null))));
    if (enabled) {
      rule.enable();
    } else {
      rule.disable();
    }
  }

  private void requireUnique(AlertRule alertRule) {
    if (alertRuleRepository.existsSameAs(alertRule)) {
      throw new AlertRuleAlreadyExistsException();
    }
  }

  @Transactional
  public AlertRule enableAlertRule(Long networkId, Long deviceId, Long taskId, Long alertRuleId) {
    var alertRule = getAlertRule(networkId, deviceId, taskId, alertRuleId);
    alertRule.enable();
    return alertRule;
  }

  @Transactional
  public AlertRule disableAlertRule(Long networkId, Long deviceId, Long taskId, Long alertRuleId) {
    var alertRule = getAlertRule(networkId, deviceId, taskId, alertRuleId);
    alertRule.disable();
    return alertRule;
  }

  @Transactional
  public void deleteAlertRule(Long networkId, Long deviceId, Long taskId, Long alertRuleId) {
    var alertRule = getAlertRule(networkId, deviceId, taskId, alertRuleId);
    alertRuleRepository.delete(alertRule);
  }
}
