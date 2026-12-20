package pl.sgorski.nethelt.webapi.features.alert_rule.service;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.sgorski.nethelt.webapi.features.alert_rule.domain.Alert;
import pl.sgorski.nethelt.webapi.features.alert_rule.domain.AlertCheck;
import pl.sgorski.nethelt.webapi.features.alert_rule.domain.AlertConditionType;
import pl.sgorski.nethelt.webapi.features.alert_rule.domain.AlertRule;
import pl.sgorski.nethelt.webapi.features.alert_rule.dto.event.AlertFiredEvent;
import pl.sgorski.nethelt.webapi.features.alert_rule.dto.event.AlertResolvedEvent;
import pl.sgorski.nethelt.webapi.features.alert_rule.repository.AlertRepository;
import pl.sgorski.nethelt.webapi.features.alert_rule.repository.AlertRuleRepository;

@Slf4j
@Service
@RequiredArgsConstructor
public class AlertEvaluationService {

  private static final List<AlertConditionType> TIME_BASED =
      List.of(AlertConditionType.NO_SUCCESS_FOR, AlertConditionType.NO_DATA_FOR);

  private final AlertRuleRepository alertRuleRepository;
  private final AlertRepository alertRepository;
  private final AlertConditionChecker alertConditionChecker;
  private final ApplicationEventPublisher eventPublisher;

  public List<Long> findRuleIdsToEvaluateOnResults(Collection<Long> taskIds) {
    return alertRuleRepository.findIdsByTaskIdInAndConditionTypeIn(
        taskIds, AlertConditionType.RESULT_BASED);
  }

  public List<Long> findRuleIdsToEvaluateOnAiResults(Collection<Long> taskIds) {
    return alertRuleRepository.findIdsByTaskIdInAndConditionTypeIn(
        taskIds, List.of(AlertConditionType.AI_ANOMALY));
  }

  public List<Long> findRuleIdsToEvaluatePeriodically() {
    return alertRuleRepository.findIdsByConditionTypeInOrFiring(TIME_BASED);
  }

  /**
   * Locks the rule, so two evaluations of the same rule (new results and the job) cannot both
   * change its state. A notification is sent only when the state changes.
   */
  @Transactional
  public void evaluate(Long ruleId, Instant now) {
    alertRuleRepository.findByIdForUpdate(ruleId).ifPresent(rule -> evaluate(rule, now));
  }

  private void evaluate(AlertRule rule, Instant now) {
    if (!rule.isActive()) {
      if (rule.resolve()) closeOpenAlert(rule, now);
      return;
    }
    var check = alertConditionChecker.check(rule, now);
    if (check.breached() && rule.fire()) {
      alertRepository.save(new Alert(rule, now, check.value()));
      log.info("Alert rule {} fired: {}", rule.getId(), rule.describe());
      eventPublisher.publishEvent(firedEvent(rule, check));
    } else if (!check.breached() && rule.resolve()) {
      closeOpenAlert(rule, now);
      log.info("Alert rule {} resolved", rule.getId());
      eventPublisher.publishEvent(resolvedEvent(rule));
    }
  }

  private void closeOpenAlert(AlertRule rule, Instant now) {
    alertRepository
        .findFirstByRuleAndResolvedAtIsNullOrderByFiredAtDesc(rule)
        .ifPresent(alert -> alert.resolve(now));
  }

  private static AlertFiredEvent firedEvent(AlertRule rule, AlertCheck check) {
    var device = rule.getTask().getDevice();
    var network = device.getNetwork();
    return new AlertFiredEvent(
        network.getUser().getId(),
        network.getId(),
        network.getName(),
        device.getId(),
        device.getName(),
        rule.getTask().getId(),
        rule.getConditionType(),
        rule.describe(),
        check.value());
  }

  private static AlertResolvedEvent resolvedEvent(AlertRule rule) {
    var device = rule.getTask().getDevice();
    var network = device.getNetwork();
    return new AlertResolvedEvent(
        network.getUser().getId(),
        network.getId(),
        network.getName(),
        device.getId(),
        device.getName(),
        rule.getTask().getId(),
        rule.getConditionType(),
        rule.describe());
  }
}
