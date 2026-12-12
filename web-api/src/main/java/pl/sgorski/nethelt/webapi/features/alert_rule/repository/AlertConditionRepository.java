package pl.sgorski.nethelt.webapi.features.alert_rule.repository;

import java.time.Instant;
import java.util.List;
import org.jspecify.annotations.Nullable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;
import pl.sgorski.nethelt.webapi.features.alert_rule.domain.ResultCounts;
import pl.sgorski.nethelt.webapi.features.monitoring_result.domain.MonitoringResult;

/** Read-only queries over the results of one task that the alert conditions are checked with. */
public interface AlertConditionRepository extends Repository<MonitoringResult, Long> {

  @Query(
      """
      SELECT r.success FROM MonitoringResult r
      WHERE r.task.id = :taskId
      ORDER BY r.executedAt DESC
      LIMIT :limit
      """)
  List<Boolean> findLatestSuccessFlags(@Param("taskId") Long taskId, @Param("limit") int limit);

  /** Only successful checks, a failed one has the timeout as its response time. */
  @Query(
      """
      SELECT CAST(AVG(r.responseTimeMs) AS Double) FROM MonitoringResult r
      WHERE r.task.id = :taskId AND r.success = true AND r.executedAt >= :from
      """)
  @Nullable Double findAvgSuccessfulResponseTimeSince(
      @Param("taskId") Long taskId, @Param("from") Instant from);

  @Query(
      """
      SELECT new pl.sgorski.nethelt.webapi.features.alert_rule.domain.ResultCounts(
               COUNT(r), COALESCE(CAST(SUM(CASE WHEN r.success THEN 0 ELSE 1 END) AS Long), 0L))
      FROM MonitoringResult r
      WHERE r.task.id = :taskId AND r.executedAt >= :from
      """)
  ResultCounts countResultsSince(@Param("taskId") Long taskId, @Param("from") Instant from);

  @Query(
      """
      SELECT a.anomaly FROM AiAnalysisResult a
      WHERE a.task.id = :taskId
      ORDER BY a.windowStart DESC
      LIMIT :limit
      """)
  List<Boolean> findLatestAiAnomalyFlags(@Param("taskId") Long taskId, @Param("limit") int limit);

  @Query("SELECT MAX(r.executedAt) FROM MonitoringResult r WHERE r.task.id = :taskId")
  @Nullable Instant findLastExecutedAt(@Param("taskId") Long taskId);

  @Query(
      """
      SELECT MAX(r.executedAt) FROM MonitoringResult r
      WHERE r.task.id = :taskId AND r.success = true
      """)
  @Nullable Instant findLastSuccessfulExecutedAt(@Param("taskId") Long taskId);
}
