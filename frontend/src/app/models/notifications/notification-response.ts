import { AlertConditionType } from '../alerts/alert-condition-type';
import { NotificationType } from './notification-type';

export interface NotificationResponse {
  id: number;
  type: NotificationType;
  title: string;
  content: string;
  networkId: number | null;
  deviceId: number | null;
  taskId: number | null;
  conditionType: AlertConditionType | null;
  createdAt: string;
  readAt: string | null;
}
