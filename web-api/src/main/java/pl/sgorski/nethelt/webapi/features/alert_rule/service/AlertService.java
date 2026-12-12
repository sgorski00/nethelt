package pl.sgorski.nethelt.webapi.features.alert_rule.service;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import pl.sgorski.nethelt.webapi.features.alert_rule.domain.Alert;
import pl.sgorski.nethelt.webapi.features.alert_rule.repository.AlertRepository;

@Service
@RequiredArgsConstructor
public class AlertService {

  private final AlertRepository alertRepository;

  public Page<Alert> getAlerts(
      Long networkId,
      @Nullable Long deviceId,
      @Nullable Long taskId,
      boolean active,
      Pageable pageable) {
    return alertRepository.findAllInNetwork(networkId, deviceId, taskId, active, pageable);
  }

  public List<Alert> getActiveAlerts(Long networkId) {
    return alertRepository.findActiveInNetwork(networkId);
  }
}
