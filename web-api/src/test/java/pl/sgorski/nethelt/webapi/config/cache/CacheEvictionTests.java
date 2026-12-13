package pl.sgorski.nethelt.webapi.config.cache;

import static org.junit.jupiter.api.Assertions.*;

import java.net.Inet4Address;
import java.time.Duration;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.CacheManager;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.support.TransactionTemplate;
import pl.sgorski.nethelt.webapi.config.PostgresIntegrationTest;
import pl.sgorski.nethelt.webapi.features.agent.domain.Agent;
import pl.sgorski.nethelt.webapi.features.agent.domain.AgentStatus;
import pl.sgorski.nethelt.webapi.features.agent.repository.AgentRepository;
import pl.sgorski.nethelt.webapi.features.agent.service.AgentWebService;
import pl.sgorski.nethelt.webapi.features.device.domain.Device;
import pl.sgorski.nethelt.webapi.features.device.domain.DeviceType;
import pl.sgorski.nethelt.webapi.features.device.dto.command.DeviceUpdateCommand;
import pl.sgorski.nethelt.webapi.features.device.repository.DeviceRepository;
import pl.sgorski.nethelt.webapi.features.device.service.DeviceService;
import pl.sgorski.nethelt.webapi.features.monitoring_task.domain.TaskType;
import pl.sgorski.nethelt.webapi.features.monitoring_task.dto.command.MonitoringTaskUpdateCommand;
import pl.sgorski.nethelt.webapi.features.monitoring_task.dto.command.configuration.PingTaskConfigurationCommand;
import pl.sgorski.nethelt.webapi.features.monitoring_task.repository.MonitoringTaskRepository;
import pl.sgorski.nethelt.webapi.features.monitoring_task.service.MonitoringTaskClientService;
import pl.sgorski.nethelt.webapi.features.monitoring_task.service.MonitoringTaskService;
import pl.sgorski.nethelt.webapi.features.network.domain.Network;
import pl.sgorski.nethelt.webapi.features.network.repository.NetworkRepository;
import pl.sgorski.nethelt.webapi.features.network.service.NetworkService;
import pl.sgorski.nethelt.webapi.features.user.domain.User;
import pl.sgorski.nethelt.webapi.features.user.repository.UserRepository;
import pl.sgorski.nethelt.webapi.notification.domain.NotificationChannel;
import pl.sgorski.nethelt.webapi.notification.service.NotificationPreferencesService;
import pl.sgorski.nethelt.webapi.security.agent.AgentPrincipal;
import pl.sgorski.nethelt.webapi.security.agent.AgentPrincipalService;
import pl.sgorski.nethelt.webapi.utils.TestMonitoringTaskFactory;

/**
 * Data changed directly in the database stays invisible while it is cached, which shows that a read
 * really comes from the cache.
 */
@TestPropertySource(properties = "spring.cache.type=caffeine")
class CacheEvictionTests extends PostgresIntegrationTest {

  @Autowired private CacheManager cacheManager;
  @Autowired private TransactionTemplate transactionTemplate;
  @Autowired private JdbcTemplate jdbcTemplate;
  @Autowired private UserRepository userRepository;
  @Autowired private NetworkRepository networkRepository;
  @Autowired private DeviceRepository deviceRepository;
  @Autowired private MonitoringTaskRepository monitoringTaskRepository;
  @Autowired private AgentRepository agentRepository;

  @Autowired private MonitoringTaskClientService monitoringTaskClientService;
  @Autowired private MonitoringTaskService monitoringTaskService;
  @Autowired private DeviceService deviceService;
  @Autowired private NetworkService networkService;
  @Autowired private AgentWebService agentWebService;
  @Autowired private AgentPrincipalService agentPrincipalService;
  @Autowired private NotificationPreferencesService notificationPreferencesService;

  private Long userId;
  private Long networkId;
  private Long deviceId;
  private Long taskId;
  private Long agentId;

  @BeforeEach
  void setUp() {
    transactionTemplate.executeWithoutResult(
        status -> {
          var user = userRepository.save(new User(UUID.randomUUID() + "@example.com", "hash"));
          var network = networkRepository.save(new Network(user, "Cache", null));
          var device =
              deviceRepository.save(
                  new Device(
                      network,
                      "Router",
                      Inet4Address.ofLiteral("192.168.0.1"),
                      DeviceType.NETWORK_DEVICE));
          var task =
              monitoringTaskRepository.save(
                  TestMonitoringTaskFactory.createTask(
                      device, TaskType.PING, Duration.ofSeconds(30)));
          var agent =
              agentRepository.save(new Agent(network, "Agent", UUID.randomUUID().toString()));
          userId = user.getId();
          networkId = network.getId();
          deviceId = device.getId();
          taskId = task.getId();
          agentId = agent.getId();
        });
  }

  @Test
  void activeTasks_shouldBeServedFromCache_untilTaskIsChanged() {
    var first = monitoringTaskClientService.getActiveTasks(networkId);
    jdbcTemplate.update("update monitoring_tasks set is_enabled = false where id = ?", taskId);

    var cached = monitoringTaskClientService.getActiveTasks(networkId);
    assertEquals(1, cached.size());
    assertEquals(first, cached);
    assertNotNull(cacheManager.getCache(CacheNames.AGENT_MONITORING_TASKS).get(networkId));

    monitoringTaskService.updateMonitoringTask(
        networkId,
        deviceId,
        taskId,
        new MonitoringTaskUpdateCommand(90, new PingTaskConfigurationCommand(1000)));

    assertTrue(monitoringTaskClientService.getActiveTasks(networkId).isEmpty());
  }

  @Test
  void activeTasks_shouldBeEvicted_whenTaskIsDisabled() {
    assertEquals(1, monitoringTaskClientService.getActiveTasks(networkId).size());

    monitoringTaskService.disableMonitoringTask(networkId, deviceId, taskId);

    assertTrue(monitoringTaskClientService.getActiveTasks(networkId).isEmpty());
  }

  @Test
  void activeTasks_shouldBeEvicted_whenDeviceIsChanged() {
    monitoringTaskClientService.getActiveTasks(networkId);

    deviceService.updateDevice(
        networkId, deviceId, new DeviceUpdateCommand(null, "10.0.0.1", null));

    var tasks = monitoringTaskClientService.getActiveTasks(networkId);
    assertEquals("10.0.0.1", tasks.getFirst().deviceIp());
  }

  @Test
  void activeTasks_shouldBeEvicted_whenNetworkIsDeleted() {
    monitoringTaskClientService.getActiveTasks(networkId);

    networkService.deleteNetwork(networkId);

    assertNull(cacheManager.getCache(CacheNames.AGENT_MONITORING_TASKS).get(networkId));
  }

  @Test
  void agentPrincipal_shouldBeServedFromCache_untilAgentIsDisabled() {
    var expected = new AgentPrincipal(agentId, networkId);
    assertEquals(expected, agentPrincipalService.findActivePrincipal(agentId).orElseThrow());
    jdbcTemplate.update("update network_agents set status = 'DISABLED' where id = ?", agentId);
    assertEquals(expected, agentPrincipalService.findActivePrincipal(agentId).orElseThrow());

    agentWebService.changeStatus(networkId, AgentStatus.DISABLED);

    assertTrue(agentPrincipalService.findActivePrincipal(agentId).isEmpty());
  }

  @Test
  void agentPrincipal_shouldBeEvicted_whenAgentIsDeleted() {
    agentPrincipalService.findActivePrincipal(agentId);

    agentWebService.deleteAgent(networkId);

    assertTrue(agentPrincipalService.findActivePrincipal(agentId).isEmpty());
  }

  @Test
  void enabledChannels_shouldBeEvicted_whenChannelIsDisabledOrEnabled() {
    assertTrue(
        notificationPreferencesService
            .getEnabledChannels(userId)
            .contains(NotificationChannel.EMAIL));

    notificationPreferencesService.disableChannel(userId, NotificationChannel.EMAIL);
    assertFalse(
        notificationPreferencesService
            .getEnabledChannels(userId)
            .contains(NotificationChannel.EMAIL));

    notificationPreferencesService.enableChannel(userId, NotificationChannel.EMAIL);
    assertTrue(
        notificationPreferencesService
            .getEnabledChannels(userId)
            .contains(NotificationChannel.EMAIL));
  }
}
