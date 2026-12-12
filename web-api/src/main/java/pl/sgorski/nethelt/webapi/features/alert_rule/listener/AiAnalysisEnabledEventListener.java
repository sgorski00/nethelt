package pl.sgorski.nethelt.webapi.features.alert_rule.listener;

import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import pl.sgorski.nethelt.webapi.features.alert_rule.service.AlertRuleService;
import pl.sgorski.nethelt.webapi.features.monitoring_task.dto.event.AiAnalysisEnabledEvent;

@Component
@RequiredArgsConstructor
public class AiAnalysisEnabledEventListener {

  private final AlertRuleService alertRuleService;

  @EventListener
  public void handle(AiAnalysisEnabledEvent event) {
    alertRuleService.setAiAnomalyNotifications(event.taskId(), event.notifyOnAnomaly());
  }
}
