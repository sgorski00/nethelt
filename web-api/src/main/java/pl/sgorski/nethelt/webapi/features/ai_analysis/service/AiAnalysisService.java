package pl.sgorski.nethelt.webapi.features.ai_analysis.service;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import pl.sgorski.nethelt.webapi.features.ai_analysis.domain.DeviceNorm;
import pl.sgorski.nethelt.webapi.features.ai_analysis.domain.PingWindow;
import pl.sgorski.nethelt.webapi.features.ai_analysis.domain.TaskAnalysisInput;
import pl.sgorski.nethelt.webapi.features.monitoring_task.domain.AiSensitivity;
import pl.sgorski.nethelt.webapi.http.client.ai_model.AiModelClient;
import pl.sgorski.nethelt.webapi.http.client.ai_model.dto.request.PredictNormRequest;
import pl.sgorski.nethelt.webapi.http.client.ai_model.dto.request.PredictRequest;
import pl.sgorski.nethelt.webapi.http.client.ai_model.dto.request.PredictWindowRequest;

/**
 * Sends new PING windows of tasks with AI analysis enabled to the model and stores its answers. One
 * request per sensitivity, because the sensitivity is set for the whole request.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AiAnalysisService {

  private final AiAnalysisInputService aiAnalysisInputService;
  private final AiAnalysisResultService aiAnalysisResultService;
  private final AiModelClient aiModelClient;

  public void analyse(Instant now) {
    var inputsBySensitivity =
        aiAnalysisInputService.collect(now).stream()
            .collect(Collectors.groupingBy(TaskAnalysisInput::sensitivity));
    inputsBySensitivity.forEach(this::analyse);
  }

  private void analyse(AiSensitivity sensitivity, List<TaskAnalysisInput> inputs) {
    try {
      var response = aiModelClient.predict(request(sensitivity, inputs));
      var saved = aiAnalysisResultService.saveNewWindows(inputs, response.results());
      log.debug("Saved {} AI analysis results of {} tasks", saved, inputs.size());
    } catch (RestClientException e) {
      log.warn(
          "AI model API unavailable, {} tasks with {} sensitivity not analysed: {}",
          inputs.size(),
          sensitivity,
          e.getMessage());
    }
  }

  private static PredictRequest request(AiSensitivity sensitivity, List<TaskAnalysisInput> inputs) {
    var windows = inputs.stream().flatMap(input -> windows(input).stream()).toList();
    var norms = new HashMap<String, PredictNormRequest>();
    inputs.stream()
        .filter(input -> input.norm() != null)
        .forEach(input -> norms.put(input.deviceId(), norm(input.norm())));
    return new PredictRequest(sensitivity.name(), windows, norms);
  }

  private static List<PredictWindowRequest> windows(TaskAnalysisInput input) {
    return input.windows().stream().map(window -> window(input, window)).toList();
  }

  private static PredictWindowRequest window(TaskAnalysisInput input, PingWindow window) {
    return new PredictWindowRequest(
        input.deviceId(),
        input.deviceType().aiModelType().name(),
        window.windowStart(),
        window.nPings(),
        window.nSuccessful(),
        window.pingAvgMs(),
        window.packetLoss());
  }

  private static PredictNormRequest norm(DeviceNorm norm) {
    return new PredictNormRequest(
        norm.median(), norm.spread(), norm.lossRate(), norm.historyMinutes());
  }
}
