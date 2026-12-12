import { TaskType } from '../tasks/task-type';

export interface AlertResponse {
  id: number;
  ruleId: number;
  deviceId: number;
  deviceName: string;
  taskId: number;
  taskType: TaskType;
  condition: string;
  firedAt: string;
  resolvedAt: string | null;
  value: number | null;
}

export function countByKey(alerts: AlertResponse[], key: (alert: AlertResponse) => number) {
  const counts = new Map<number, number>();
  for (const alert of alerts) counts.set(key(alert), (counts.get(key(alert)) ?? 0) + 1);
  return counts;
}
