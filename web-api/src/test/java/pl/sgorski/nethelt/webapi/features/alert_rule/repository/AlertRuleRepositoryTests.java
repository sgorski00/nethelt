package pl.sgorski.nethelt.webapi.features.alert_rule.repository;

import static org.junit.jupiter.api.Assertions.*;

import jakarta.persistence.EntityManager;
import java.time.Duration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import pl.sgorski.nethelt.webapi.config.PostgresIntegrationTest;
import pl.sgorski.nethelt.webapi.features.alert_rule.domain.AlertConditionType;
import pl.sgorski.nethelt.webapi.features.alert_rule.domain.AlertRule;
import pl.sgorski.nethelt.webapi.features.alert_rule.domain.AlertRuleParameters;
import pl.sgorski.nethelt.webapi.features.device.domain.DeviceType;
import pl.sgorski.nethelt.webapi.features.monitoring_task.domain.MonitoringTask;
import pl.sgorski.nethelt.webapi.features.monitoring_task.domain.TaskType;
import pl.sgorski.nethelt.webapi.utils.TestDeviceFactory;
import pl.sgorski.nethelt.webapi.utils.TestMonitoringTaskFactory;
import pl.sgorski.nethelt.webapi.utils.TestNetworkFactory;
import pl.sgorski.nethelt.webapi.utils.TestUserFactory;

@Transactional
public class AlertRuleRepositoryTests extends PostgresIntegrationTest {

  @Autowired private AlertRuleRepository alertRuleRepository;
  @Autowired private EntityManager entityManager;

  private MonitoringTask ping;
  private MonitoringTask otherPing;
  private AlertRule saved;

  @BeforeEach
  void setUp() {
    var user = TestUserFactory.createLocalUser("alert-rules@example.com");
    var network = TestNetworkFactory.createNetwork(user, "Rules", null);
    var router =
        TestDeviceFactory.createDevice(network, "Router", "10.0.0.1", DeviceType.NETWORK_DEVICE);
    ping = TestMonitoringTaskFactory.createTask(router, TaskType.PING, Duration.ofSeconds(30));
    otherPing = TestMonitoringTaskFactory.createTask(router, TaskType.PING, Duration.ofSeconds(60));
    saved = rule(ping, AlertConditionType.NO_SUCCESS_FOR, 5);
    for (var entity : new Object[] {user, network, router, ping, otherPing, saved}) {
      entityManager.persist(entity);
    }
    entityManager.flush();
  }

  @Test
  void existsSameAs_shouldFindRuleWithSameConditionAndParameters() {
    assertTrue(alertRuleRepository.existsSameAs(rule(ping, AlertConditionType.NO_SUCCESS_FOR, 5)));
  }

  @Test
  void existsSameAs_shouldAllowDifferentParametersTypeOrTask() {
    assertFalse(
        alertRuleRepository.existsSameAs(rule(ping, AlertConditionType.NO_SUCCESS_FOR, 30)));
    assertFalse(alertRuleRepository.existsSameAs(rule(ping, AlertConditionType.NO_DATA_FOR, 5)));
    assertFalse(
        alertRuleRepository.existsSameAs(rule(otherPing, AlertConditionType.NO_SUCCESS_FOR, 5)));
  }

  @Test
  void existsSameAs_shouldSkipTheRuleItself() {
    assertFalse(alertRuleRepository.existsSameAs(saved));
  }

  private static AlertRule rule(MonitoringTask task, AlertConditionType type, int minutes) {
    return new AlertRule(task, type, new AlertRuleParameters(null, null, minutes));
  }
}
