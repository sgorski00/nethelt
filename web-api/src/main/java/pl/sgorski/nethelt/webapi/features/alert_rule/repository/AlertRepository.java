package pl.sgorski.nethelt.webapi.features.alert_rule.repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import pl.sgorski.nethelt.webapi.features.alert_rule.domain.Alert;
import pl.sgorski.nethelt.webapi.features.alert_rule.domain.AlertRule;

public interface AlertRepository extends JpaRepository<Alert, Long> {
  Optional<Alert> findFirstByRuleAndResolvedAtIsNullOrderByFiredAtDesc(AlertRule rule);
}
