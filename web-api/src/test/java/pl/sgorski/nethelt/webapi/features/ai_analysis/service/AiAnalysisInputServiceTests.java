package pl.sgorski.nethelt.webapi.features.ai_analysis.service;

import static org.junit.jupiter.api.Assertions.*;

import jakarta.persistence.EntityManager;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import pl.sgorski.nethelt.webapi.config.PostgresIntegrationTest;
import pl.sgorski.nethelt.webapi.features.ai_analysis.domain.AiAnalysisResult;
import pl.sgorski.nethelt.webapi.features.ai_analysis.domain.BaselineStatus;
import pl.sgorski.nethelt.webapi.features.ai_analysis.domain.TaskAnalysisInput;
import pl.sgorski.nethelt.webapi.features.device.domain.Device;
import pl.sgorski.nethelt.webapi.features.device.domain.DeviceType;
import pl.sgorski.nethelt.webapi.features.monitoring_result.domain.MonitoringResult;
import pl.sgorski.nethelt.webapi.features.monitoring_result.domain.extension.PingResultExtension;
import pl.sgorski.nethelt.webapi.features.monitoring_task.domain.AiSensitivity;
import pl.sgorski.nethelt.webapi.features.monitoring_task.domain.MonitoringTask;
import pl.sgorski.nethelt.webapi.features.monitoring_task.domain.TaskType;
import pl.sgorski.nethelt.webapi.utils.TestDeviceFactory;
import pl.sgorski.nethelt.webapi.utils.TestMonitoringTaskFactory;
import pl.sgorski.nethelt.webapi.utils.TestNetworkFactory;
import pl.sgorski.nethelt.webapi.utils.TestUserFactory;

@Transactional
public class AiAnalysisInputServiceTests extends PostgresIntegrationTest {

  private static final Instant NOW = Instant.parse("2026-10-10T12:00:30Z");
  // the window 11:59 is still open for late results, so 11:58 is the last one analysed
  private static final Instant UNTIL = Instant.parse("2026-10-10T11:59:00Z");

  @Autowired private AiAnalysisInputService aiAnalysisInputService;
  @Autowired private EntityManager entityManager;

  private Device router;
  private MonitoringTask ping;

  @BeforeEach
  void setUp() {
    var user = TestUserFactory.createLocalUser("ai@example.com");
    var network = TestNetworkFactory.createNetwork(user, "AI", null);
    router =
        TestDeviceFactory.createDevice(network, "Router", "10.0.0.1", DeviceType.NETWORK_DEVICE);
    ping = task(TaskType.PING, true);
    persist(user, network, router, ping, task(TaskType.PING, false), task(TaskType.TELNET, false));
    ping.enableAiAnalysis(AiSensitivity.HIGH);
  }

  @Test
  void collect_shouldTakeOnlyPingTasksWithAiAnalysisEnabled() {
    windowsOf(ping, Instant.parse("2026-10-10T11:50:00Z"), 3, 10, 4.0);

    var inputs = aiAnalysisInputService.collect(NOW);

    assertEquals(1, inputs.size());
    assertEquals(ping.getId(), inputs.getFirst().taskId());
    assertEquals(DeviceType.NETWORK_DEVICE, inputs.getFirst().deviceType());
    assertEquals(AiSensitivity.HIGH, inputs.getFirst().sensitivity());
  }

  @Test
  void collect_shouldStartOneHourBack_whenTaskWasNeverAnalysed() {
    windowsOf(ping, UNTIL.minus(Duration.ofHours(2)), 125, 10, 4.0);

    var input = single(aiAnalysisInputService.collect(NOW));

    assertEquals(UNTIL.minus(Duration.ofHours(1)), input.firstNewWindow());
    assertEquals(
        input.firstNewWindow().minusSeconds(5 * 60), input.windows().getFirst().windowStart());
    assertEquals(UNTIL.minusSeconds(60), input.windows().getLast().windowStart());
  }

  @Test
  void collect_shouldContinueAfterLastAnalysedWindow_withFiveEarlierWindowsAsContext() {
    windowsOf(ping, Instant.parse("2026-10-10T11:30:00Z"), 29, 10, 4.0);
    persist(analysed(Instant.parse("2026-10-10T11:50:00Z"), false));

    var input = single(aiAnalysisInputService.collect(NOW));

    assertEquals(Instant.parse("2026-10-10T11:51:00Z"), input.firstNewWindow());
    assertEquals(Instant.parse("2026-10-10T11:46:00Z"), input.windows().getFirst().windowStart());
    assertEquals(13, input.windows().size());
  }

  @Test
  void collect_shouldSkipTask_whenNoNewWindowIsComplete() {
    windowsOf(ping, Instant.parse("2026-10-10T11:50:00Z"), 9, 10, 4.0);
    persist(analysed(Instant.parse("2026-10-10T11:58:00Z"), false));

    assertTrue(aiAnalysisInputService.collect(NOW).isEmpty());
  }

  @Test
  void collect_shouldComputeNormWithoutOutagesAndAnomalies() {
    var start = Instant.parse("2026-10-10T09:00:00Z");
    windowsOf(ping, start, 4, 10, 4.0);
    windowsOf(ping, start.plusSeconds(4 * 60), 1, 0, null);
    windowsOf(ping, start.plusSeconds(5 * 60), 2, 10, 80.0);
    persist(analysed(start.plusSeconds(5 * 60), true), analysed(start.plusSeconds(6 * 60), true));
    windowsOf(ping, UNTIL.minusSeconds(60), 1, 10, 4.0);

    var norm = single(aiAnalysisInputService.collect(NOW)).norm();

    assertNotNull(norm);
    assertEquals(4.0, norm.median(), 1e-9);
    assertEquals(4, norm.historyMinutes());
  }

  private MonitoringTask task(TaskType type, boolean aiAnalysisEnabled) {
    var task = TestMonitoringTaskFactory.createTask(router, type, Duration.ofSeconds(6));
    if (aiAnalysisEnabled) {
      task.enableAiAnalysis(AiSensitivity.MEDIUM);
    }
    return task;
  }

  /** {@code count} one-minute windows of 10 pings each, from {@code from}. */
  private void windowsOf(
      MonitoringTask task, Instant from, int count, int successful, @Nullable Double avgMs) {
    for (int minute = 0; minute < count; minute++) {
      for (int i = 0; i < 10; i++) {
        var executedAt = from.plusSeconds(60L * minute + 6L * i);
        var success = i < successful;
        persist(
            new MonitoringResult(
                task,
                executedAt,
                success,
                null,
                success && avgMs != null ? avgMs.longValue() : null,
                new PingResultExtension()));
      }
    }
    entityManager.flush();
  }

  private AiAnalysisResult analysed(Instant windowStart, boolean anomaly) {
    return new AiAnalysisResult(
        ping, windowStart, 0.5, anomaly, BaselineStatus.READY, "test-model");
  }

  private static TaskAnalysisInput single(List<TaskAnalysisInput> inputs) {
    assertEquals(1, inputs.size());
    return inputs.getFirst();
  }

  private void persist(Object... entities) {
    for (var entity : entities) {
      entityManager.persist(entity);
    }
    entityManager.flush();
  }
}
