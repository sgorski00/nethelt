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

  Optional<AlertRule> findFirstByTaskIdAndConditionType(
      Long taskId, AlertConditionType conditionType);

  Optional<AlertRule> findByTaskAndId(MonitoringTask task, Long alertRuleId);

  @Query(
      """
      SELECT COUNT(r) > 0 FROM AlertRule r
      WHERE r.task = :#{#rule.task}
        AND r.conditionType = :#{#rule.conditionType}
        AND ((r.count IS NULL AND :#{#rule.count} IS NULL) OR r.count = :#{#rule.count})
        AND ((r.threshold IS NULL AND :#{#rule.threshold} IS NULL)
             OR r.threshold = :#{#rule.threshold})
        AND ((r.minutes IS NULL AND :#{#rule.minutes} IS NULL) OR r.minutes = :#{#rule.minutes})
        AND (:#{#rule.id} IS NULL OR r.id <> :#{#rule.id})
      """)
  boolean existsSameAs(@Param("rule") AlertRule rule);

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
