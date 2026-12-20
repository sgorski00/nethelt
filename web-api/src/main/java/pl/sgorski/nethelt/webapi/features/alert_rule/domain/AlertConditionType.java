package pl.sgorski.nethelt.webapi.features.alert_rule.domain;

import java.util.Set;

public enum AlertConditionType {
  CONSECUTIVE_FAILURES, // count failed results in a row
  RESPONSE_TIME_ABOVE, // average response time above threshold ms in the last minutes
  PACKET_LOSS_ABOVE, // packet loss above threshold % in the last minutes, PING only
  NO_SUCCESS_FOR, // no successful result for minutes
  NO_DATA_FOR, // no result at all for minutes
  AI_ANOMALY; // the AI analysis marked one of the recent minutes as an anomaly, one rule per task

  /** Checked when new results arrive, the others only by the scheduled job. */
  public static final Set<AlertConditionType> RESULT_BASED =
      Set.of(CONSECUTIVE_FAILURES, RESPONSE_TIME_ABOVE, PACKET_LOSS_ABOVE);
}
