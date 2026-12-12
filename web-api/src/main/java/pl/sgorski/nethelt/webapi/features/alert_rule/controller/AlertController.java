package pl.sgorski.nethelt.webapi.features.alert_rule.controller;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.parameters.P;
import org.springframework.web.bind.annotation.*;
import pl.sgorski.nethelt.webapi.features.alert_rule.dto.response.AlertResponse;
import pl.sgorski.nethelt.webapi.features.alert_rule.mapper.AlertRuleMapper;
import pl.sgorski.nethelt.webapi.features.alert_rule.service.AlertService;

@RestController
@RequestMapping(value = "/networks/{networkId}/alerts", version = "1")
@RequiredArgsConstructor
@PreAuthorize("@networkAuthorization.isOwner(authentication, #networkId)")
public class AlertController {

  private final AlertService alertService;
  private final AlertRuleMapper alertRuleMapper;

  @GetMapping
  public ResponseEntity<Page<AlertResponse>> getAlerts(
      @P("networkId") @PathVariable("networkId") Long networkId,
      @RequestParam(name = "deviceId", required = false) @Nullable Long deviceId,
      @RequestParam(name = "taskId", required = false) @Nullable Long taskId,
      @RequestParam(name = "active", defaultValue = "false") boolean active,
      Pageable pageable) {
    var alerts =
        alertService
            .getAlerts(networkId, deviceId, taskId, active, pageable)
            .map(alertRuleMapper::toResponse);
    return ResponseEntity.ok(alerts);
  }

  @GetMapping("/active")
  public ResponseEntity<List<AlertResponse>> getActiveAlerts(
      @P("networkId") @PathVariable("networkId") Long networkId) {
    var alerts =
        alertService.getActiveAlerts(networkId).stream().map(alertRuleMapper::toResponse).toList();
    return ResponseEntity.ok(alerts);
  }
}
