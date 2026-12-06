package pl.sgorski.nethelt.webapi.features.ai_analysis.repository;

import static org.junit.jupiter.api.Assertions.*;

import jakarta.persistence.EntityManager;
import java.time.Duration;
import java.time.Instant;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import pl.sgorski.nethelt.webapi.config.PostgresIntegrationTest;
import pl.sgorski.nethelt.webapi.features.ai_analysis.domain.PingWindow;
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
public class PingWindowRepositoryTests extends PostgresIntegrationTest {

  private static final Instant START = Instant.parse("2026-10-10T10:00:00Z");

  @Autowired private PingWindowRepository pingWindowRepository;
  @Autowired private EntityManager entityManager;

  private MonitoringTask ping;

  @BeforeEach
  void setUp() {
    var user = TestUserFactory.createLocalUser("windows@example.com");
    var network = TestNetworkFactory.createNetwork(user, "Windows", null);
    var router =
        TestDeviceFactory.createDevice(network, "Router", "10.0.0.1", DeviceType.NETWORK_DEVICE);
    ping = TestMonitoringTaskFactory.createTask(router, TaskType.PING, Duration.ofSeconds(20));
    var other = TestMonitoringTaskFactory.createTask(router, TaskType.PING, Duration.ofSeconds(20));
    persist(user, network, router, ping, other);

    persist(result(ping, 0, true, 4L), result(ping, 20, true, 6L), result(ping, 40, false, null));
    persist(result(ping, 70, false, null), result(ping, 90, false, null));
    persist(result(ping, 200, true, 9L));
    persist(result(other, 10, true, 100L));
    entityManager.flush();
  }

  @Test
  void findWindows_shouldAggregateResultsOfTheTaskPerMinute() {
    var windows = pingWindowRepository.findWindows(ping.getId(), START, START.plusSeconds(180));

    assertEquals(2, windows.size());
    assertEquals(new PingWindow(START, 3, 2, 5.0), windows.get(0));
    assertEquals(new PingWindow(START.plusSeconds(60), 2, 0, null), windows.get(1));
  }

  @Test
  void findWindows_shouldSkipMinutesWithoutResults() {
    var windows = pingWindowRepository.findWindows(ping.getId(), START, START.plusSeconds(300));

    assertEquals(START.plusSeconds(180), windows.get(2).windowStart());
  }

  private MonitoringResult result(
      MonitoringTask task, int second, boolean success, @Nullable Long responseTimeMs) {
    return new MonitoringResult(
        task, START.plusSeconds(second), success, null, responseTimeMs, new PingResultExtension());
  }

  private void persist(Object... entities) {
    for (var entity : entities) {
      entityManager.persist(entity);
    }
  }
}
