package pl.sgorski.nethelt.webapi.features.ai_analysis.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import pl.sgorski.nethelt.webapi.features.ai_analysis.domain.AiAnalysisResult;
import pl.sgorski.nethelt.webapi.features.ai_analysis.domain.BaselineStatus;
import pl.sgorski.nethelt.webapi.features.ai_analysis.domain.PingWindow;
import pl.sgorski.nethelt.webapi.features.ai_analysis.domain.TaskAnalysisInput;
import pl.sgorski.nethelt.webapi.features.ai_analysis.dto.event.AiAnalysisResultsAddedEvent;
import pl.sgorski.nethelt.webapi.features.ai_analysis.repository.AiAnalysisResultRepository;
import pl.sgorski.nethelt.webapi.features.device.domain.DeviceType;
import pl.sgorski.nethelt.webapi.features.monitoring_task.domain.AiSensitivity;
import pl.sgorski.nethelt.webapi.features.monitoring_task.repository.MonitoringTaskRepository;
import pl.sgorski.nethelt.webapi.http.client.ai_model.dto.response.PredictResultResponse;
import pl.sgorski.nethelt.webapi.utils.TestMonitoringTaskFactory;

@ExtendWith(MockitoExtension.class)
public class AiAnalysisResultServiceTests {

  private static final Instant FIRST_NEW = Instant.parse("2026-10-10T11:58:00Z");

  @Mock private AiAnalysisResultRepository aiAnalysisResultRepository;
  @Mock private MonitoringTaskRepository monitoringTaskRepository;
  @Mock private ApplicationEventPublisher eventPublisher;
  @InjectMocks private AiAnalysisResultService aiAnalysisResultService;

  @Test
  @SuppressWarnings("unchecked")
  void saveNewWindows_shouldSkipContextWindowsAndUnknownDevices() {
    var task = TestMonitoringTaskFactory.createTask();
    when(monitoringTaskRepository.getReferenceById(5L)).thenReturn(task);
    var input =
        new TaskAnalysisInput(
            5L,
            DeviceType.LAN_CLIENT,
            AiSensitivity.MEDIUM,
            List.of(new PingWindow(FIRST_NEW, 10, 10, 3.0)),
            FIRST_NEW,
            null);

    var saved =
        aiAnalysisResultService.saveNewWindows(
            List.of(input),
            List.of(
                result("5", FIRST_NEW.minusSeconds(60), true),
                result("5", FIRST_NEW, true),
                result("6", FIRST_NEW, true)));

    assertEquals(1, saved);
    ArgumentCaptor<List<AiAnalysisResult>> entities = ArgumentCaptor.forClass(List.class);
    verify(aiAnalysisResultRepository).saveAll(entities.capture());
    var entity = entities.getValue().getFirst();
    assertEquals(task, entity.getTask());
    assertEquals(FIRST_NEW, entity.getWindowStart());
    assertTrue(entity.isAnomaly());
    assertEquals(BaselineStatus.LEARNING, entity.getBaselineStatus());
    assertEquals("v1", entity.getModelVersion());
    verify(eventPublisher).publishEvent(any(AiAnalysisResultsAddedEvent.class));
  }

  private static PredictResultResponse result(
      String deviceId, Instant windowStart, boolean anomaly) {
    return new PredictResultResponse(
        deviceId,
        OffsetDateTime.ofInstant(windowStart, ZoneOffset.UTC),
        0.8,
        anomaly,
        "LEARNING",
        "v1");
  }
}
