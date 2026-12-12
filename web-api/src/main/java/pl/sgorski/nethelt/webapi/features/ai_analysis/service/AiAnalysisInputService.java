package pl.sgorski.nethelt.webapi.features.ai_analysis.service;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.sgorski.nethelt.webapi.features.ai_analysis.domain.DeviceNorm;
import pl.sgorski.nethelt.webapi.features.ai_analysis.domain.PingWindow;
import pl.sgorski.nethelt.webapi.features.ai_analysis.domain.TaskAnalysisInput;
import pl.sgorski.nethelt.webapi.features.ai_analysis.repository.AiAnalysisResultRepository;
import pl.sgorski.nethelt.webapi.features.ai_analysis.repository.PingWindowRepository;
import pl.sgorski.nethelt.webapi.features.monitoring_task.domain.MonitoringTask;
import pl.sgorski.nethelt.webapi.features.monitoring_task.domain.TaskType;
import pl.sgorski.nethelt.webapi.features.monitoring_task.repository.MonitoringTaskRepository;

@Service
@RequiredArgsConstructor
public class AiAnalysisInputService {

  /**
   * A window is analysed this long after it ends. The agent sends each result right after the
   * check, so later results  are left out of the analysis.
   */
  static final Duration LATE_RESULTS_GRACE = Duration.ofSeconds(15);

  /** After a pause only the last hour is analysed. */
  static final Duration MAX_CATCH_UP = Duration.ofHours(1);

  /**
   * Earlier windows sent with the new ones; the model needs up to 4 suspicious minutes in a row.
   */
  static final Duration CONTEXT = Duration.ofMinutes(5);

  /** The norm uses the last 7 days of data, looked for in at most the last 30 calendar days. */
  static final int NORM_WINDOWS = 7 * 24 * 60;

  static final Duration NORM_LOOKBACK = Duration.ofDays(30);

  private final MonitoringTaskRepository monitoringTaskRepository;
  private final PingWindowRepository pingWindowRepository;
  private final AiAnalysisResultRepository aiAnalysisResultRepository;

  @Transactional(readOnly = true)
  public List<TaskAnalysisInput> collect(Instant now) {
    var until = now.minus(LATE_RESULTS_GRACE).truncatedTo(ChronoUnit.MINUTES);
    return monitoringTaskRepository.findAllWithAiAnalysisEnabled(TaskType.PING).stream()
        .map(task -> collect(task, until))
        .flatMap(Optional::stream)
        .toList();
  }

  private Optional<TaskAnalysisInput> collect(MonitoringTask task, Instant until) {
    var firstNewWindow = firstNewWindow(task.getId(), until);
    var windows =
        pingWindowRepository.findWindows(task.getId(), firstNewWindow.minus(CONTEXT), until);
    var hasNewWindow = windows.stream().anyMatch(w -> !w.windowStart().isBefore(firstNewWindow));
    return !hasNewWindow
        ? Optional.empty()
        : Optional.of(
            new TaskAnalysisInput(
                task.getId(),
                task.getDevice().getType(),
                task.getAiSensitivity(),
                windows,
                firstNewWindow,
                norm(task.getId(), firstNewWindow)));
  }

  private Instant firstNewWindow(Long taskId, Instant until) {
    var earliest = until.minus(MAX_CATCH_UP);
    return aiAnalysisResultRepository
        .findLastWindowStart(taskId)
        .map(last -> last.plus(PingWindow.LENGTH))
        .filter(next -> next.isAfter(earliest))
        .orElse(earliest);
  }

  /**
   * Minutes the model flagged as anomalies are left out, so a long problem does not become normal.
   */
  private @Nullable DeviceNorm norm(Long taskId, Instant before) {
    var from = before.minus(NORM_LOOKBACK);
    var anomalies = aiAnalysisResultRepository.findAnomalyWindowStarts(taskId, from, before);
    var history =
        pingWindowRepository.findWindows(taskId, from, before).stream()
            .filter(window -> !window.isOutage() && !anomalies.contains(window.windowStart()))
            .toList();
    var newest = history.subList(Math.max(0, history.size() - NORM_WINDOWS), history.size());
    return DeviceNorm.from(newest).orElse(null);
  }
}
