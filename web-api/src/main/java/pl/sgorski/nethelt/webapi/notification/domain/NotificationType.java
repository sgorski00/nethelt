package pl.sgorski.nethelt.webapi.notification.domain;

import java.util.Locale;

public enum NotificationType {
  GENERIC,
  WELCOME,
  PASSWORD_RESET,
  ADMIN_PASSWORD_RESET,
  AGENT_OFFLINE,
  AGENT_ONLINE,
  AGENT_DISABLED,
  AGENT_ACTIVATED,
  AGENT_TOKEN_RENEWED,
  ALERT_FIRED,
  ALERT_RESOLVED,
  SCAN_FINISHED,
  SCAN_FAILED,
  SCAN_TIMED_OUT;

  public String templateName() {
    return name().toLowerCase(Locale.ROOT).replace('_', '-');
  }
}
