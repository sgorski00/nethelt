package pl.sgorski.nethelt.webapi.exception.domain.alert_rule;

import pl.sgorski.nethelt.webapi.exception.application.AlreadyExistsException;

public final class AlertRuleAlreadyExistsException extends AlreadyExistsException {
  public AlertRuleAlreadyExistsException() {
    super("The task already has the same alert rule.");
  }
}
