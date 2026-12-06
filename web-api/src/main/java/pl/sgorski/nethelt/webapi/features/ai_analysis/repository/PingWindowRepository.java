package pl.sgorski.nethelt.webapi.features.ai_analysis.repository;

import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;
import pl.sgorski.nethelt.webapi.features.ai_analysis.domain.PingWindow;
import pl.sgorski.nethelt.webapi.features.monitoring_result.domain.MonitoringResult;

public interface PingWindowRepository extends Repository<MonitoringResult, Long> {

  @Query(
      """
      SELECT new pl.sgorski.nethelt.webapi.features.ai_analysis.domain.PingWindow(
               CAST(FLOOR(EXTRACT(EPOCH FROM r.executedAt) / 60) AS Long) AS minute,
               COUNT(r),
               CAST(SUM(CASE WHEN r.success THEN 1 ELSE 0 END) AS Long),
               CAST(AVG(CASE WHEN r.success THEN r.responseTimeMs END) AS Double))
      FROM MonitoringResult r
      WHERE r.task.id = :taskId
        AND r.executedAt >= :from
        AND r.executedAt < :to
      GROUP BY minute
      ORDER BY minute
      """)
  List<PingWindow> findWindows(
      @Param("taskId") Long taskId, @Param("from") Instant from, @Param("to") Instant to);
}
