package pl.sgorski.nethelt.webapi.features.monitoring_task.service;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.sgorski.nethelt.webapi.config.cache.CacheNames;
import pl.sgorski.nethelt.webapi.features.monitoring_task.dto.response.MonitoringTaskClientResponse;
import pl.sgorski.nethelt.webapi.features.monitoring_task.mapper.MonitoringTaskMapper;

@Service
@RequiredArgsConstructor
public class MonitoringTaskClientService {

  private final MonitoringTaskService monitoringTaskService;
  private final MonitoringTaskMapper monitoringTaskMapper;

  @Cacheable(cacheNames = CacheNames.AGENT_MONITORING_TASKS, key = "#p0")
  @Transactional(readOnly = true)
  public List<MonitoringTaskClientResponse> getActiveTasks(Long networkId) {
    return monitoringTaskService.getActiveMonitoringTasks(networkId).stream()
        .map(monitoringTaskMapper::toClientResponse)
        .toList();
  }
}
