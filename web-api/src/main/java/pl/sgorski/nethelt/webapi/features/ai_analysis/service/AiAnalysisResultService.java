package pl.sgorski.nethelt.webapi.features.ai_analysis.service;

import jakarta.annotation.Nullable;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.sgorski.nethelt.webapi.features.ai_analysis.domain.AiAnalysisResult;
import pl.sgorski.nethelt.webapi.features.ai_analysis.domain.BaselineStatus;
import pl.sgorski.nethelt.webapi.features.ai_analysis.domain.TaskAnalysisInput;
import pl.sgorski.nethelt.webapi.features.ai_analysis.dto.event.AiAnalysisResultsAddedEvent;
import pl.sgorski.nethelt.webapi.features.ai_analysis.repository.AiAnalysisResultRepository;
import pl.sgorski.nethelt.webapi.features.monitoring_task.repository.MonitoringTaskRepository;
import pl.sgorski.nethelt.webapi.http.client.ai_model.dto.response.PredictResultResponse;

@Service
@RequiredArgsConstructor
public class AiAnalysisResultService {

  private final AiAnalysisResultRepository aiAnalysisResultRepository;
  private final MonitoringTaskRepository monitoringTaskRepository;
  private final ApplicationEventPublisher eventPublisher;

  /** Saves the answers for new windows only, the earlier ones were sent just as context. */
  @Transactional
  public int saveNewWindows(List<TaskAnalysisInput> inputs, List<PredictResultResponse> results) {
    Map<String, TaskAnalysisInput> inputsByDeviceId =
        inputs.stream().collect(Collectors.toMap(TaskAnalysisInput::deviceId, Function.identity()));
    var newResults =
        results.stream()
            .filter(result -> isNew(result, inputsByDeviceId.get(result.deviceId())))
            .map(result -> toEntity(result, inputsByDeviceId.get(result.deviceId())))
            .toList();
    aiAnalysisResultRepository.saveAll(newResults);
    if (!newResults.isEmpty()) {
      var taskIds =
          newResults.stream().map(result -> result.getTask().getId()).collect(Collectors.toSet());
      eventPublisher.publishEvent(new AiAnalysisResultsAddedEvent(taskIds));
    }
    return newResults.size();
  }

  private boolean isNew(PredictResultResponse result, @Nullable TaskAnalysisInput input) {
    return input != null && !result.windowStart().toInstant().isBefore(input.firstNewWindow());
  }

  private AiAnalysisResult toEntity(PredictResultResponse result, TaskAnalysisInput input) {
    return new AiAnalysisResult(
        monitoringTaskRepository.getReferenceById(input.taskId()),
        result.windowStart().toInstant(),
        result.score(),
        result.anomaly(),
        BaselineStatus.valueOf(result.baselineStatus()),
        result.modelVersion());
  }
}
