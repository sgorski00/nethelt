package pl.sgorski.nethelt.webapi.features.alert_rule.controller;

import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.parameters.P;
import org.springframework.web.bind.annotation.*;
import pl.sgorski.nethelt.webapi.features.alert_rule.dto.request.AlertRuleRequest;
import pl.sgorski.nethelt.webapi.features.alert_rule.dto.response.AlertRuleResponse;
import pl.sgorski.nethelt.webapi.features.alert_rule.mapper.AlertRuleMapper;
import pl.sgorski.nethelt.webapi.features.alert_rule.service.AlertRuleService;

@RestController
@RequestMapping(
    value = "/networks/{networkId}/devices/{deviceId}/tasks/{taskId}/alert-rules",
    version = "1")
@RequiredArgsConstructor
@PreAuthorize("@networkAuthorization.isOwner(authentication, #networkId)")
public class AlertRuleController {

  private final AlertRuleService alertRuleService;
  private final AlertRuleMapper alertRuleMapper;

  @GetMapping
  public ResponseEntity<List<AlertRuleResponse>> getAlertRules(
      @P("networkId") @PathVariable("networkId") Long networkId,
      @PathVariable("deviceId") Long deviceId,
      @PathVariable("taskId") Long taskId) {
    var alertRules =
        alertRuleService.getAlertRules(networkId, deviceId, taskId).stream()
            .map(alertRuleMapper::toResponse)
            .toList();
    return ResponseEntity.ok(alertRules);
  }

  @GetMapping("/{alertRuleId}")
  public ResponseEntity<AlertRuleResponse> getAlertRule(
      @P("networkId") @PathVariable("networkId") Long networkId,
      @PathVariable("deviceId") Long deviceId,
      @PathVariable("taskId") Long taskId,
      @PathVariable("alertRuleId") Long alertRuleId) {
    var alertRule = alertRuleService.getAlertRule(networkId, deviceId, taskId, alertRuleId);
    return ResponseEntity.ok(alertRuleMapper.toResponse(alertRule));
  }

  @PostMapping
  public ResponseEntity<AlertRuleResponse> createAlertRule(
      @P("networkId") @PathVariable("networkId") Long networkId,
      @PathVariable("deviceId") Long deviceId,
      @PathVariable("taskId") Long taskId,
      @RequestBody @Valid AlertRuleRequest request) {
    var command = alertRuleMapper.toCommand(request);
    var alertRule = alertRuleService.createAlertRule(networkId, deviceId, taskId, command);
    return ResponseEntity.status(HttpStatus.CREATED).body(alertRuleMapper.toResponse(alertRule));
  }

  @PutMapping("/{alertRuleId}")
  public ResponseEntity<AlertRuleResponse> updateAlertRule(
      @P("networkId") @PathVariable("networkId") Long networkId,
      @PathVariable("deviceId") Long deviceId,
      @PathVariable("taskId") Long taskId,
      @PathVariable("alertRuleId") Long alertRuleId,
      @RequestBody @Valid AlertRuleRequest request) {
    var command = alertRuleMapper.toCommand(request);
    var alertRule =
        alertRuleService.updateAlertRule(networkId, deviceId, taskId, alertRuleId, command);
    return ResponseEntity.ok(alertRuleMapper.toResponse(alertRule));
  }

  @PatchMapping("/{alertRuleId}/enable")
  public ResponseEntity<AlertRuleResponse> enableAlertRule(
      @P("networkId") @PathVariable("networkId") Long networkId,
      @PathVariable("deviceId") Long deviceId,
      @PathVariable("taskId") Long taskId,
      @PathVariable("alertRuleId") Long alertRuleId) {
    var alertRule = alertRuleService.enableAlertRule(networkId, deviceId, taskId, alertRuleId);
    return ResponseEntity.ok(alertRuleMapper.toResponse(alertRule));
  }

  @PatchMapping("/{alertRuleId}/disable")
  public ResponseEntity<AlertRuleResponse> disableAlertRule(
      @P("networkId") @PathVariable("networkId") Long networkId,
      @PathVariable("deviceId") Long deviceId,
      @PathVariable("taskId") Long taskId,
      @PathVariable("alertRuleId") Long alertRuleId) {
    var alertRule = alertRuleService.disableAlertRule(networkId, deviceId, taskId, alertRuleId);
    return ResponseEntity.ok(alertRuleMapper.toResponse(alertRule));
  }

  @DeleteMapping("/{alertRuleId}")
  public ResponseEntity<Void> deleteAlertRule(
      @P("networkId") @PathVariable("networkId") Long networkId,
      @PathVariable("deviceId") Long deviceId,
      @PathVariable("taskId") Long taskId,
      @PathVariable("alertRuleId") Long alertRuleId) {
    alertRuleService.deleteAlertRule(networkId, deviceId, taskId, alertRuleId);
    return ResponseEntity.noContent().build();
  }
}
