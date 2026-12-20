package pl.sgorski.nethelt.webapi.features.ai_analysis.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.*;

import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.client.ResourceAccessException;
import pl.sgorski.nethelt.webapi.features.ai_analysis.domain.DeviceNorm;
import pl.sgorski.nethelt.webapi.features.ai_analysis.domain.PingWindow;
import pl.sgorski.nethelt.webapi.features.ai_analysis.domain.TaskAnalysisInput;
import pl.sgorski.nethelt.webapi.features.device.domain.DeviceType;
import pl.sgorski.nethelt.webapi.features.monitoring_task.domain.AiSensitivity;
import pl.sgorski.nethelt.webapi.http.client.ai_model.AiModelClient;
import pl.sgorski.nethelt.webapi.http.client.ai_model.dto.request.PredictRequest;
import pl.sgorski.nethelt.webapi.http.client.ai_model.dto.response.PredictResponse;

@ExtendWith(MockitoExtension.class)
public class AiAnalysisServiceTests {

  private static final Instant NOW = Instant.parse("2026-10-10T12:00:30Z");
  private static final Instant WINDOW = Instant.parse("2026-10-10T11:58:00Z");

  @Mock private AiAnalysisInputService aiAnalysisInputService;
  @Mock private AiAnalysisResultService aiAnalysisResultService;
  @Mock private AiModelClient aiModelClient;
  @InjectMocks private AiAnalysisService aiAnalysisService;

  @Test
  void analyse_shouldSendOneRequestPerSensitivity() {
    when(aiAnalysisInputService.collect(NOW))
        .thenReturn(
            List.of(
                input(1L, AiSensitivity.LOW, null),
                input(2L, AiSensitivity.HIGH, null),
                input(3L, AiSensitivity.HIGH, null)));
    when(aiModelClient.predict(any())).thenReturn(new PredictResponse("v1", List.of()));

    aiAnalysisService.analyse(NOW);

    var requests = ArgumentCaptor.forClass(PredictRequest.class);
    verify(aiModelClient, times(2)).predict(requests.capture());
    var high =
        requests.getAllValues().stream().filter(r -> r.sensitivity().equals("HIGH")).findFirst();
    assertEquals(2, high.orElseThrow().windows().size());
    verify(aiAnalysisResultService, times(2)).saveNewWindows(anyList(), anyList());
  }

  @Test
  void analyse_shouldSendWindowsAndNormUnderTheTaskId() {
    var norm = new DeviceNorm(4.0, 0.5, 0.01, 2000);
    when(aiAnalysisInputService.collect(NOW))
        .thenReturn(List.of(input(7L, AiSensitivity.MEDIUM, norm)));
    when(aiModelClient.predict(any())).thenReturn(new PredictResponse("v1", List.of()));

    aiAnalysisService.analyse(NOW);

    var request = ArgumentCaptor.forClass(PredictRequest.class);
    verify(aiModelClient).predict(request.capture());
    var window = request.getValue().windows().getFirst();
    assertEquals("7", window.deviceId());
    assertEquals("NETWORK_DEVICE", window.deviceType());
    assertEquals(WINDOW, window.windowStart());
    assertEquals(0.1, window.packetLoss(), 1e-9);
    assertEquals(2000, request.getValue().norms().get("7").historyMinutes());
  }

  @Test
  void analyse_shouldUseLanClientModel_forExternalService() {
    when(aiAnalysisInputService.collect(NOW))
        .thenReturn(List.of(input(7L, DeviceType.WAN_SERVICE, AiSensitivity.MEDIUM, null)));
    when(aiModelClient.predict(any())).thenReturn(new PredictResponse("v1", List.of()));

    aiAnalysisService.analyse(NOW);

    var request = ArgumentCaptor.forClass(PredictRequest.class);
    verify(aiModelClient).predict(request.capture());
    assertEquals("LAN_CLIENT", request.getValue().windows().getFirst().deviceType());
  }

  @Test
  void analyse_shouldNotSendRequest_whenNothingToAnalyse() {
    when(aiAnalysisInputService.collect(NOW)).thenReturn(List.of());

    aiAnalysisService.analyse(NOW);

    verifyNoInteractions(aiModelClient, aiAnalysisResultService);
  }

  @Test
  void analyse_shouldKeepGoing_whenApiIsUnavailable() {
    when(aiAnalysisInputService.collect(NOW))
        .thenReturn(
            List.of(input(1L, AiSensitivity.LOW, null), input(2L, AiSensitivity.HIGH, null)));
    when(aiModelClient.predict(any()))
        .thenThrow(new ResourceAccessException("Connection refused"))
        .thenReturn(new PredictResponse("v1", List.of()));

    assertDoesNotThrow(() -> aiAnalysisService.analyse(NOW));
    verify(aiAnalysisResultService, times(1)).saveNewWindows(anyList(), anyList());
  }

  private static TaskAnalysisInput input(Long taskId, AiSensitivity sensitivity, DeviceNorm norm) {
    return input(taskId, DeviceType.NETWORK_DEVICE, sensitivity, norm);
  }

  private static TaskAnalysisInput input(
      Long taskId, DeviceType deviceType, AiSensitivity sensitivity, DeviceNorm norm) {
    return new TaskAnalysisInput(
        taskId, deviceType, sensitivity, List.of(new PingWindow(WINDOW, 10, 9, 4.0)), WINDOW, norm);
  }
}
