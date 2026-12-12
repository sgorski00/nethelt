package pl.sgorski.nethelt.webapi.features.alert_rule.domain;

public enum AlertConditionType {
  CONSECUTIVE_FAILURES, // count failed results in a row
  RESPONSE_TIME_ABOVE, // average response time above threshold ms in the last minutes
  PACKET_LOSS_ABOVE, // packet loss above threshold % in the last minutes, PING only
  NO_SUCCESS_FOR, // no successful result for minutes
  NO_DATA_FOR // no result at all for minutes
}
