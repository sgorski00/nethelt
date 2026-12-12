package pl.sgorski.nethelt.webapi.features.alert_rule.repository;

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
import pl.sgorski.nethelt.webapi.features.device.domain.DeviceType;
import pl.sgorski.nethelt.webapi.features.monitoring_result.domain.MonitoringResult;
import pl.sgorski.nethelt.webapi.features.monitoring_result.domain.extension.PingResultExtension;
import pl.sgorski.nethelt.webapi.features.monitoring_task.domain.MonitoringTask;
import pl.sgorski.nethelt.webapi.features.monitoring_task.domain.TaskType;
import pl.sgorski.nethelt.webapi.utils.TestDeviceFactory;
import pl.sgorski.nethelt.webapi.utils.TestMonitoringTaskFactory;
import pl.sgorski.nethelt.webapi.utils.TestNetworkFactory;
import pl.sgorski.nethelt.webapi.utils.TestUserFactory;

@Transactional
public class AlertConditionRepositoryTests extends PostgresIntegrationTest {

  private static final Instant NOW = Instant.parse("2026-12-12T10:00:00Z");

  @Autowired private AlertConditionRepository alertConditionRepository;
  @Autowired private EntityManager entityManager;

  private MonitoringTask ping;

  @BeforeEach
  void setUp() {
    var user = TestUserFactory.createLocalUser("alerts@example.com");
    var network = TestNetworkFactory.createNetwork(user, "Alerts", null);
    var router =
        TestDeviceFactory.createDevice(network, "Router", "10.0.0.1", DeviceType.NETWORK_DEVICE);
    ping = TestMonitoringTaskFactory.createTask(router, TaskType.PING, Duration.ofSeconds(30));
    persist(user, network, router, ping);
    persist(result(NOW.minusSeconds(400), true, 10L));
    persist(result(NOW.minusSeconds(200), true, 30L));
    persist(result(NOW.minusSeconds(100), false, 999L));
    persist(result(NOW.minusSeconds(50), false, 999L));
    persist(aiResult(NOW.minusSeconds(180), true));
    persist(aiResult(NOW.minusSeconds(120), false));
    persist(aiResult(NOW.minusSeconds(60), true));
    entityManager.flush();
  }

  @Test
  void findLatestSuccessFlags_shouldReturnNewestFirst() {
    assertEquals(
        List.of(false, false, true),
        alertConditionRepository.findLatestSuccessFlags(ping.getId(), 3));
  }

  @Test
  void findAvgSuccessfulResponseTimeSince_shouldIgnoreFailedAndOlderResults() {
    assertEquals(
        30.0,
        alertConditionRepository.findAvgSuccessfulResponseTimeSince(
            ping.getId(), NOW.minusSeconds(300)));
  }

  @Test
  void countResultsSince_shouldCountFailed() {
    var counts = alertConditionRepository.countResultsSince(ping.getId(), NOW.minusSeconds(300));

    assertEquals(3, counts.total());
    assertEquals(2, counts.failed());
  }

  @Test
  void countResultsSince_shouldReturnZeros_whenNoResults() {
    var counts = alertConditionRepository.countResultsSince(ping.getId(), NOW);

    assertEquals(0, counts.total());
    assertEquals(0, counts.failed());
  }

  @Test
  void findLastExecutedAt_shouldReturnLastAnyAndLastSuccessful() {
    assertEquals(NOW.minusSeconds(50), alertConditionRepository.findLastExecutedAt(ping.getId()));
    assertEquals(
        NOW.minusSeconds(200), alertConditionRepository.findLastSuccessfulExecutedAt(ping.getId()));
  }

  @Test
  void findLatestAiAnomalyFlags_shouldReturnNewestWindowFirst() {
    assertEquals(
        List.of(true, false), alertConditionRepository.findLatestAiAnomalyFlags(ping.getId(), 2));
  }

  private AiAnalysisResult aiResult(Instant windowStart, boolean anomaly) {
    return new AiAnalysisResult(
        ping, windowStart, anomaly ? 0.9 : 0.1, anomaly, BaselineStatus.READY, "test");
  }

  private MonitoringResult result(Instant executedAt, boolean success, @Nullable Long ms) {
    return new MonitoringResult(ping, executedAt, success, null, ms, new PingResultExtension());
  }

  private void persist(Object... entities) {
    for (var entity : entities) {
      entityManager.persist(entity);
    }
  }
}
