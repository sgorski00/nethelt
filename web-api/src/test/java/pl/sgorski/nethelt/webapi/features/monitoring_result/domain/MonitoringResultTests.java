package pl.sgorski.nethelt.webapi.features.monitoring_result.domain;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import pl.sgorski.nethelt.webapi.features.monitoring_result.domain.extension.PingResultExtension;
import pl.sgorski.nethelt.webapi.features.monitoring_result.domain.extension.TelnetResultExtension;
import pl.sgorski.nethelt.webapi.features.monitoring_task.domain.TaskType;
import pl.sgorski.nethelt.webapi.utils.TestMonitoringTaskFactory;

public class MonitoringResultTests {

  private static final Instant EXECUTED_AT = Instant.parse("2026-12-12T10:00:00Z");

  @Test
  void constructor_shouldMarkFailure_whenTelnetPortClosed() {
    var task = TestMonitoringTaskFactory.createTask(TaskType.TELNET, Duration.ofSeconds(10));

    var result =
        new MonitoringResult(task, EXECUTED_AT, true, null, 5L, new TelnetResultExtension(false));

    assertFalse(result.isSuccess());
  }

  @Test
  void constructor_shouldKeepSuccess_whenExtensionConfirmsIt() {
    var task = TestMonitoringTaskFactory.createTask(TaskType.PING, Duration.ofSeconds(10));

    var result = new MonitoringResult(task, EXECUTED_AT, true, null, 5L, new PingResultExtension());

    assertTrue(result.isSuccess());
  }
}
