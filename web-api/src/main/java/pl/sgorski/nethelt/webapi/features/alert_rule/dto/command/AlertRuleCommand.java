package pl.sgorski.nethelt.webapi.features.alert_rule.dto.command;

import pl.sgorski.nethelt.webapi.features.alert_rule.domain.AlertConditionType;
import pl.sgorski.nethelt.webapi.features.alert_rule.domain.AlertRuleParameters;

public record AlertRuleCommand(AlertConditionType conditionType, AlertRuleParameters parameters) {}
