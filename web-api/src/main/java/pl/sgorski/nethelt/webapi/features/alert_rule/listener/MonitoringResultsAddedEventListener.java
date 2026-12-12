package pl.sgorski.nethelt.webapi.features.alert_rule.listener;

import java.time.Instant;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import pl.sgorski.nethelt.webapi.features.alert_rule.service.AlertEvaluationService;
import pl.sgorski.nethelt.webapi.features.monitoring_result.dto.event.MonitoringResultsAddedEvent;

@Slf4j
@Component
@RequiredArgsConstructor
public class MonitoringResultsAddedEventListener {

  private final AlertEvaluationService alertEvaluationService;

  @Async
  @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
  public void handle(MonitoringResultsAddedEvent event) {
    var now = Instant.now();
    for (var ruleId : alertEvaluationService.findRuleIdsToEvaluateOnResults(event.taskIds())) {
      try {
        alertEvaluationService.evaluate(ruleId, now);
      } catch (Exception e) {
        log.error("Failed to evaluate alert rule with ID {}", ruleId, e);
      }
    }
  }
}
