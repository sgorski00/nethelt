package pl.sgorski.nethelt.webapi.features.ai_analysis.repository;

import java.time.Instant;
import java.util.Optional;
import java.util.Set;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pl.sgorski.nethelt.webapi.features.ai_analysis.domain.AiAnalysisResult;

public interface AiAnalysisResultRepository extends JpaRepository<AiAnalysisResult, Long> {

  @Query("SELECT MAX(r.windowStart) FROM AiAnalysisResult r WHERE r.task.id = :taskId")
  Optional<Instant> findLastWindowStart(@Param("taskId") Long taskId);

  @Query(
      """
      SELECT r.windowStart FROM AiAnalysisResult r
      WHERE r.task.id = :taskId AND r.anomaly = true
        AND r.windowStart >= :from AND r.windowStart < :to
      """)
  Set<Instant> findAnomalyWindowStarts(
      @Param("taskId") Long taskId, @Param("from") Instant from, @Param("to") Instant to);
}
