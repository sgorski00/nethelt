package pl.sgorski.nethelt.webapi.features.alert_rule.repository;

import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pl.sgorski.nethelt.webapi.features.alert_rule.domain.AlertConditionType;
import pl.sgorski.nethelt.webapi.features.alert_rule.domain.AlertRule;
import pl.sgorski.nethelt.webapi.features.monitoring_task.domain.MonitoringTask;

public interface AlertRuleRepository extends JpaRepository<AlertRule, Long> {
  List<AlertRule> findAllByTaskOrderById(MonitoringTask task);

  Optional<AlertRule> findByTaskAndId(MonitoringTask task, Long alertRuleId);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("SELECT r FROM AlertRule r WHERE r.id = :id")
  Optional<AlertRule> findByIdForUpdate(@Param("id") Long id);

  @Query(
      """
      SELECT r.id FROM AlertRule r
      WHERE r.task.id IN :taskIds AND r.conditionType IN :types
      """)
  List<Long> findIdsByTaskIdInAndConditionTypeIn(
      @Param("taskIds") Collection<Long> taskIds,
      @Param("types") Collection<AlertConditionType> types);

  /** Rules checked by time, and every firing rule, so it resolves when it is no longer active. */
  @Query(
      """
      SELECT r.id FROM AlertRule r
      WHERE r.conditionType IN :types
         OR r.state = pl.sgorski.nethelt.webapi.features.alert_rule.domain.AlertRuleState.FIRING
      """)
  List<Long> findIdsByConditionTypeInOrFiring(@Param("types") Collection<AlertConditionType> types);
}
