package pl.sgorski.nethelt.webapi.exception.domain.alert_rule;

import pl.sgorski.nethelt.webapi.exception.application.NotFoundException;

public final class AlertRuleNotFoundException extends NotFoundException {
  public AlertRuleNotFoundException() {
    super("Alert rule not found");
  }
}
