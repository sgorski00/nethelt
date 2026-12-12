package pl.sgorski.nethelt.webapi.exception.domain.alert_rule;

import pl.sgorski.nethelt.webapi.exception.application.ValidationFailedException;

public final class AlertRuleValidationFailedException extends ValidationFailedException {
  public AlertRuleValidationFailedException(String cause) {
    super("Alert rule validation failed: " + cause);
  }
}
