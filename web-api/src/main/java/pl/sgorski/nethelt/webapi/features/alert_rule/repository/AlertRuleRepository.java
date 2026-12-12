package pl.sgorski.nethelt.webapi.features.alert_rule.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import pl.sgorski.nethelt.webapi.features.alert_rule.domain.AlertRule;
import pl.sgorski.nethelt.webapi.features.monitoring_task.domain.MonitoringTask;

public interface AlertRuleRepository extends JpaRepository<AlertRule, Long> {
  List<AlertRule> findAllByTaskOrderById(MonitoringTask task);

  Optional<AlertRule> findByTaskAndId(MonitoringTask task, Long alertRuleId);
}
