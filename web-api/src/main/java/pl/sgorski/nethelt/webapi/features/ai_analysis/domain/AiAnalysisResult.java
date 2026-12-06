package pl.sgorski.nethelt.webapi.features.ai_analysis.domain;

import jakarta.persistence.*;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.jspecify.annotations.Nullable;
import pl.sgorski.nethelt.webapi.exception.domain.ai_analysis.AiAnalysisResultValidationFailedException;
import pl.sgorski.nethelt.webapi.features.monitoring_task.domain.MonitoringTask;

@Entity
@Getter
@Table(
    name = "ai_analysis_results",
    uniqueConstraints =
        @UniqueConstraint(
            name = "uq_ai_analysis_results_task_id_window_start",
            columnNames = {"task_id", "window_start"}))
@EqualsAndHashCode(exclude = "task")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AiAnalysisResult {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "task_id", nullable = false)
  private MonitoringTask task;

  @Column(nullable = false)
  private Instant windowStart;

  /** 0-1, empty when the device had no norm and answered. */
  @Column @Nullable private Double score;

  @Column(nullable = false)
  private boolean anomaly;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private BaselineStatus baselineStatus;

  @Column(nullable = false)
  private String modelVersion;

  @CreationTimestamp
  @Column(nullable = false)
  private Instant createdAt;

  public AiAnalysisResult(
      MonitoringTask task,
      Instant windowStart,
      @Nullable Double score,
      boolean anomaly,
      BaselineStatus baselineStatus,
      String modelVersion) {
    if (score != null && !(score >= 0 && score <= 1)) {
      throw new AiAnalysisResultValidationFailedException(
          "score must be between 0 and 1, got " + score);
    }
    this.task = task;
    this.windowStart = windowStart;
    this.score = score;
    this.anomaly = anomaly;
    this.baselineStatus = baselineStatus;
    this.modelVersion = modelVersion;
  }
}
