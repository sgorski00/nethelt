import { AlertConditionType } from '../alerts/alert-condition-type';
import { NotificationResponse } from './notification-response';
import { NotificationType } from './notification-type';

export interface NotificationTarget {
  path: string;
  queryParams: Record<string, number>;
}

/** The page the notification is about, null when there is nothing to show. */
export function notificationTarget(notification: NotificationResponse): NotificationTarget | null {
  switch (notification.type) {
    case NotificationType.ALERT_FIRED:
    case NotificationType.ALERT_RESOLVED:
      return {
        path:
          notification.conditionType === AlertConditionType.AI_ANOMALY
            ? '/console/metrics'
            : '/console/alerts',
        queryParams: {
          ...(notification.deviceId !== null && { deviceId: notification.deviceId }),
          ...(notification.taskId !== null && { taskId: notification.taskId }),
        },
      };
    case NotificationType.SCAN_FINISHED:
    case NotificationType.SCAN_FAILED:
    case NotificationType.SCAN_TIMED_OUT:
      return { path: '/console/discovery', queryParams: {} };
    case NotificationType.AGENT_OFFLINE:
    case NotificationType.AGENT_ONLINE:
    case NotificationType.AGENT_DISABLED:
    case NotificationType.AGENT_ACTIVATED:
    case NotificationType.AGENT_TOKEN_RENEWED:
      return { path: '/console/agent', queryParams: {} };
    default:
      return null;
  }
}
