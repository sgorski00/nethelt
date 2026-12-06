package pl.sgorski.nethelt.webapi.features.monitoring_task.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pl.sgorski.nethelt.webapi.features.device.domain.Device;
import pl.sgorski.nethelt.webapi.features.monitoring_task.domain.MonitoringTask;
import pl.sgorski.nethelt.webapi.features.monitoring_task.domain.TaskType;

public interface MonitoringTaskRepository extends JpaRepository<MonitoringTask, Long> {
  Set<MonitoringTask> findAllByDevice(Device device);

  Optional<MonitoringTask> findByDeviceAndId(Device device, Long monitoringTaskId);

  @Query(
"""
    select mt from MonitoringTask mt
    where mt.device.network.id = :networkId and mt.isEnabled = true
""")
  Set<MonitoringTask> findAllActiveByNetworkId(@Param("networkId") Long networkId);

  @Query(
"""
    select mt from MonitoringTask mt
    where mt.id = :monitoringTaskId and mt.device.network.id = :networkId
""")
  Optional<MonitoringTask> findByIdAndNetworkId(
      @Param("monitoringTaskId") Long monitoringTaskId, @Param("networkId") Long networkId);

  @Query(
"""
    select mt from MonitoringTask mt
    where mt.id in :monitoringTaskIds and mt.device.network.id = :networkId
""")
  List<MonitoringTask> findAllByIdInAndNetworkId(
      @Param("monitoringTaskIds") Collection<Long> monitoringTaskIds,
      @Param("networkId") Long networkId);

  @Query(
"""
    select mt from MonitoringTask mt
    join fetch mt.device
    where mt.type = :type and mt.isEnabled = true and mt.aiAnalysisEnabled = true
""")
  List<MonitoringTask> findAllWithAiAnalysisEnabled(@Param("type") TaskType type);
}
