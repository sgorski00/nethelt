import { AlertConditionType } from './alert-condition-type';

export interface AlertRuleRequest {
  conditionType: AlertConditionType;
  count: number | null;
  threshold: number | null;
  minutes: number | null;
}
