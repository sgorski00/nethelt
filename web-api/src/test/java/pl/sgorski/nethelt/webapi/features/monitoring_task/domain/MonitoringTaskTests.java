package pl.sgorski.nethelt.webapi.features.monitoring_task.domain;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Duration;
import org.junit.jupiter.api.Test;
import pl.sgorski.nethelt.webapi.exception.domain.ai_analysis.AiAnalysisNotAllowedException;
import pl.sgorski.nethelt.webapi.features.monitoring_task.domain.configuration.PingTaskConfiguration;
import pl.sgorski.nethelt.webapi.utils.TestDeviceFactory;
import pl.sgorski.nethelt.webapi.utils.TestMonitoringTaskFactory;

public class MonitoringTaskTests {

  @Test
  void constructor_shouldCreateCorrectObject() {
    var device = TestDeviceFactory.createDevice();
    var configuration = new PingTaskConfiguration(Duration.ofSeconds(5));
    var task = new MonitoringTask(device, TaskType.PING, Duration.ofMinutes(5), configuration);

    assertSame(device, task.getDevice());
    assertSame(configuration, task.getConfiguration());
    assertEquals(TaskType.PING, task.getType());
    assertEquals(Duration.ofMinutes(5), task.getInterval());
    assertTrue(task.isEnabled());
  }

  @Test
  void update_shouldUpdateInterval() {
    var task = TestMonitoringTaskFactory.createTask(TaskType.PING, Duration.ofMinutes(5));
    var configuration = new PingTaskConfiguration(Duration.ofSeconds(10));

    task.update(Duration.ofSeconds(30), configuration);

    assertSame(configuration, task.getConfiguration());
    assertEquals(Duration.ofSeconds(30), task.getInterval());
  }

  @Test
  void enable_shouldEnableTask() {
    var task = TestMonitoringTaskFactory.createTask();

    task.disable();
    assertFalse(task.isEnabled());
    task.enable();

    assertTrue(task.isEnabled());
  }

  @Test
  void disable_shouldDisableTask() {
    var task = TestMonitoringTaskFactory.createTask();

    assertTrue(task.isEnabled());
    task.disable();

    assertFalse(task.isEnabled());
  }

  @Test
  void constructor_shouldLeaveAiAnalysisDisabled() {
    var task = TestMonitoringTaskFactory.createTask(TaskType.PING, Duration.ofMinutes(1));

    assertFalse(task.isAiAnalysisEnabled());
    assertEquals(AiSensitivity.MEDIUM, task.getAiSensitivity());
  }

  @Test
  void enableAiAnalysis_shouldEnableAiAnalysisWithSensitivity_whenPingTask() {
    var task = TestMonitoringTaskFactory.createTask(TaskType.PING, Duration.ofMinutes(1));

    task.enableAiAnalysis(AiSensitivity.HIGH);

    assertTrue(task.isAiAnalysisEnabled());
    assertEquals(AiSensitivity.HIGH, task.getAiSensitivity());
  }

  @Test
  void enableAiAnalysis_shouldThrowException_whenNotPingTask() {
    var task = TestMonitoringTaskFactory.createTask(TaskType.TELNET, Duration.ofMinutes(1));

    assertThrows(
        AiAnalysisNotAllowedException.class, () -> task.enableAiAnalysis(AiSensitivity.LOW));
    assertFalse(task.isAiAnalysisEnabled());
  }

  @Test
  void disableAiAnalysis_shouldDisableAiAnalysis() {
    var task = TestMonitoringTaskFactory.createTask(TaskType.PING, Duration.ofMinutes(1));
    task.enableAiAnalysis(AiSensitivity.LOW);

    task.disableAiAnalysis();

    assertFalse(task.isAiAnalysisEnabled());
  }
}
