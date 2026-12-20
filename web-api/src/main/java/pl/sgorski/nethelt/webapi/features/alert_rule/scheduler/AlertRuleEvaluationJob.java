package pl.sgorski.nethelt.webapi.features.alert_rule.scheduler;

import java.time.Instant;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import pl.sgorski.nethelt.webapi.features.alert_rule.service.AlertEvaluationService;
import pl.sgorski.nethelt.webapi.features.scheduled_job.domain.JobSchedule;
import pl.sgorski.nethelt.webapi.features.scheduled_job.domain.ScheduledJob;

@Slf4j
@Component
@RequiredArgsConstructor
public class AlertRuleEvaluationJob implements ScheduledJob {

  private final AlertEvaluationService alertEvaluationService;

  @Override
  public JobSchedule schedule() {
    return JobSchedule.fixedDelay("${alert.evaluation.interval}");
  }

  @Override
  public void run() {
    try {
      var now = Instant.now();
      var ruleIds = alertEvaluationService.findRuleIdsToEvaluatePeriodically();
      log.debug("Evaluating {} alert rules", ruleIds.size());
      ruleIds.forEach(ruleId -> evaluate(ruleId, now));
    } catch (Exception e) {
      log.error("Error during alert rule evaluation", e);
    }
  }

  private void evaluate(Long ruleId, Instant now) {
    try {
      alertEvaluationService.evaluate(ruleId, now);
    } catch (Exception e) {
      log.error("Failed to evaluate alert rule with ID {}", ruleId, e);
    }
  }
}
