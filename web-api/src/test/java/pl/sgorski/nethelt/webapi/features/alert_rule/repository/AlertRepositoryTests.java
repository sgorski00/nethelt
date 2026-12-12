package pl.sgorski.nethelt.webapi.features.alert_rule.repository;

import static org.junit.jupiter.api.Assertions.*;

import jakarta.persistence.EntityManager;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Transactional;
import pl.sgorski.nethelt.webapi.config.PostgresIntegrationTest;
import pl.sgorski.nethelt.webapi.features.alert_rule.domain.Alert;
import pl.sgorski.nethelt.webapi.features.alert_rule.domain.AlertConditionType;
import pl.sgorski.nethelt.webapi.features.alert_rule.domain.AlertRule;
import pl.sgorski.nethelt.webapi.features.alert_rule.domain.AlertRuleParameters;
import pl.sgorski.nethelt.webapi.features.device.domain.Device;
import pl.sgorski.nethelt.webapi.features.device.domain.DeviceType;
import pl.sgorski.nethelt.webapi.features.monitoring_task.domain.MonitoringTask;
import pl.sgorski.nethelt.webapi.features.monitoring_task.domain.TaskType;
import pl.sgorski.nethelt.webapi.features.network.domain.Network;
import pl.sgorski.nethelt.webapi.utils.TestDeviceFactory;
import pl.sgorski.nethelt.webapi.utils.TestMonitoringTaskFactory;
import pl.sgorski.nethelt.webapi.utils.TestNetworkFactory;
import pl.sgorski.nethelt.webapi.utils.TestUserFactory;

@Transactional
public class AlertRepositoryTests extends PostgresIntegrationTest {

  private static final Instant NOW = Instant.parse("2026-12-12T10:00:00Z");

  @Autowired private AlertRepository alertRepository;
  @Autowired private EntityManager entityManager;

  private Network network;
  private Device router;
  private Alert active;

  @BeforeEach
  void setUp() {
    var user = TestUserFactory.createLocalUser("alert-history@example.com");
    network = TestNetworkFactory.createNetwork(user, "History", null);
    router =
        TestDeviceFactory.createDevice(network, "Router", "10.0.0.1", DeviceType.NETWORK_DEVICE);
    var server =
        TestDeviceFactory.createDevice(network, "Server", "10.0.0.2", DeviceType.LAN_CLIENT);
    var routerPing =
        TestMonitoringTaskFactory.createTask(router, TaskType.PING, Duration.ofSeconds(30));
    var serverPing =
        TestMonitoringTaskFactory.createTask(server, TaskType.PING, Duration.ofSeconds(30));
    var routerRule = rule(routerPing);
    var serverRule = rule(serverPing);
    var resolved = new Alert(routerRule, NOW.minusSeconds(3600), 3.0);
    resolved.resolve(NOW.minusSeconds(3000));
    active = new Alert(routerRule, NOW.minusSeconds(60), 3.0);
    var otherDevice = new Alert(serverRule, NOW.minusSeconds(30), 3.0);
    persist(user, network, router, server, routerPing, serverPing, routerRule, serverRule);
    persist(resolved, active, otherDevice);
    entityManager.flush();
  }

  @Test
  void findAllInNetwork_shouldReturnNewestFirst_andFilterByDeviceAndActive() {
    var all = alertRepository.findAllInNetwork(network.getId(), null, null, false, page());
    var ofRouter =
        alertRepository.findAllInNetwork(network.getId(), router.getId(), null, false, page());
    var activeOfRouter =
        alertRepository.findAllInNetwork(network.getId(), router.getId(), null, true, page());
    var otherNetwork =
        alertRepository.findAllInNetwork(network.getId() + 1, null, null, false, page());

    assertEquals(3, all.getTotalElements());
    assertEquals("Server", all.getContent().getFirst().getRule().getTask().getDevice().getName());
    assertEquals(2, ofRouter.getTotalElements());
    assertEquals(1, activeOfRouter.getTotalElements());
    assertEquals(active.getId(), activeOfRouter.getContent().getFirst().getId());
    assertTrue(otherNetwork.isEmpty());
  }

  @Test
  void findActiveInNetwork_shouldSkipResolved() {
    assertEquals(2, alertRepository.findActiveInNetwork(network.getId()).size());
  }

  private static PageRequest page() {
    return PageRequest.of(0, 10);
  }

  private static AlertRule rule(MonitoringTask task) {
    return new AlertRule(
        task, AlertConditionType.CONSECUTIVE_FAILURES, new AlertRuleParameters(3, null, null));
  }

  private void persist(Object... entities) {
    for (var entity : entities) {
      entityManager.persist(entity);
    }
  }
}
