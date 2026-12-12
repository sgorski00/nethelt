package pl.sgorski.nethelt.webapi.features.alert_rule.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import pl.sgorski.nethelt.webapi.features.alert_rule.domain.Alert;
import pl.sgorski.nethelt.webapi.features.alert_rule.domain.AlertRule;
import pl.sgorski.nethelt.webapi.features.alert_rule.domain.AlertRuleParameters;
import pl.sgorski.nethelt.webapi.features.alert_rule.dto.command.AlertRuleCommand;
import pl.sgorski.nethelt.webapi.features.alert_rule.dto.request.AlertRuleRequest;
import pl.sgorski.nethelt.webapi.features.alert_rule.dto.response.AlertResponse;
import pl.sgorski.nethelt.webapi.features.alert_rule.dto.response.AlertRuleResponse;

@Mapper(componentModel = "spring")
public interface AlertRuleMapper {
  @Mapping(target = "isEnabled", source = "enabled")
  @Mapping(target = "taskId", source = "task.id")
  AlertRuleResponse toResponse(AlertRule alertRule);

  @Mapping(target = "ruleId", source = "rule.id")
  @Mapping(target = "taskId", source = "rule.task.id")
  @Mapping(target = "taskType", source = "rule.task.type")
  @Mapping(target = "deviceId", source = "rule.task.device.id")
  @Mapping(target = "deviceName", source = "rule.task.device.name")
  @Mapping(target = "condition", expression = "java(alert.getRule().describe())")
  AlertResponse toResponse(Alert alert);

  default AlertRuleCommand toCommand(AlertRuleRequest request) {
    return new AlertRuleCommand(
        request.conditionType(),
        new AlertRuleParameters(request.count(), request.threshold(), request.minutes()));
  }
}
