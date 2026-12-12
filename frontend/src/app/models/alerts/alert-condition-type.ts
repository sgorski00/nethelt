import { TaskType } from '../tasks/task-type';

export enum AlertConditionType {
  CONSECUTIVE_FAILURES = 'CONSECUTIVE_FAILURES',
  RESPONSE_TIME_ABOVE = 'RESPONSE_TIME_ABOVE',
  PACKET_LOSS_ABOVE = 'PACKET_LOSS_ABOVE',
  NO_SUCCESS_FOR = 'NO_SUCCESS_FOR',
  NO_DATA_FOR = 'NO_DATA_FOR',
  AI_ANOMALY = 'AI_ANOMALY',
}

export const ALERT_CONDITION_LABELS: Record<AlertConditionType, string> = {
  [AlertConditionType.CONSECUTIVE_FAILURES]: 'Failures in a row',
  [AlertConditionType.RESPONSE_TIME_ABOVE]: 'Slow responses',
  [AlertConditionType.PACKET_LOSS_ABOVE]: 'Packet loss',
  [AlertConditionType.NO_SUCCESS_FOR]: 'Device down',
  [AlertConditionType.NO_DATA_FOR]: 'No results',
  [AlertConditionType.AI_ANOMALY]: 'AI anomaly',
};

/** Which parameters a condition type uses, the API rejects the rest as unused. */
export const ALERT_CONDITION_PARAMETERS: Record<
  AlertConditionType,
  { count?: boolean; threshold?: 'ms' | '%'; minutes?: boolean }
> = {
  [AlertConditionType.CONSECUTIVE_FAILURES]: { count: true },
  [AlertConditionType.RESPONSE_TIME_ABOVE]: { threshold: 'ms', minutes: true },
  [AlertConditionType.PACKET_LOSS_ABOVE]: { threshold: '%', minutes: true },
  [AlertConditionType.NO_SUCCESS_FOR]: { minutes: true },
  [AlertConditionType.NO_DATA_FOR]: { minutes: true },
  [AlertConditionType.AI_ANOMALY]: {},
};

export function conditionTypesFor(task: { type: TaskType }): AlertConditionType[] {
  return Object.values(AlertConditionType).filter((type) => {
    if (type === AlertConditionType.PACKET_LOSS_ABOVE) return task.type === TaskType.PING;
    // Managed by the notification switch of the AI analysis
    if (type === AlertConditionType.AI_ANOMALY) return false;
    return true;
  });
}

export interface AlertRulePreset {
  label: string;
  conditionType: AlertConditionType;
  count?: number;
  threshold?: number;
  minutes?: number;
}

export const ALERT_RULE_PRESETS: AlertRulePreset[] = [
  { label: 'Device down 5 min', conditionType: AlertConditionType.NO_SUCCESS_FOR, minutes: 5 },
  {
    label: '3 failures in a row',
    conditionType: AlertConditionType.CONSECUTIVE_FAILURES,
    count: 3,
  },
  {
    label: 'Slow, above 500 ms for 5 min',
    conditionType: AlertConditionType.RESPONSE_TIME_ABOVE,
    threshold: 500,
    minutes: 5,
  },
  {
    label: 'Packet loss above 20 % for 5 min',
    conditionType: AlertConditionType.PACKET_LOSS_ABOVE,
    threshold: 20,
    minutes: 5,
  },
  { label: 'No results 10 min', conditionType: AlertConditionType.NO_DATA_FOR, minutes: 10 },
];

/** The same wording as the alert notifications. */
export function describeCondition(rule: {
  conditionType: AlertConditionType;
  count: number | null;
  threshold: number | null;
  minutes: number | null;
}): string {
  switch (rule.conditionType) {
    case AlertConditionType.CONSECUTIVE_FAILURES:
      return `${rule.count} failed checks in a row`;
    case AlertConditionType.RESPONSE_TIME_ABOVE:
      return `average response time above ${rule.threshold} ms in the last ${rule.minutes} min`;
    case AlertConditionType.PACKET_LOSS_ABOVE:
      return `packet loss above ${rule.threshold} % in the last ${rule.minutes} min`;
    case AlertConditionType.NO_SUCCESS_FOR:
      return `no successful check for ${rule.minutes} min`;
    case AlertConditionType.NO_DATA_FOR:
      return `no results for ${rule.minutes} min`;
    case AlertConditionType.AI_ANOMALY:
      return 'anomaly found by AI';
  }
}
