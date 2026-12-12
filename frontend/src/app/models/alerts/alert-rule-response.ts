import { AlertConditionType } from './alert-condition-type';

export enum AlertRuleState {
  OK = 'OK',
  FIRING = 'FIRING',
}

export interface AlertRuleResponse {
  id: number;
  taskId: number;
  conditionType: AlertConditionType;
  count: number | null;
  threshold: number | null;
  minutes: number | null;
  isEnabled: boolean;
  state: AlertRuleState;
  createdAt: string;
  updatedAt: string;
}
