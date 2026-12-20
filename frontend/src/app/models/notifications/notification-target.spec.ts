import { AlertConditionType } from '../alerts/alert-condition-type';
import { NotificationResponse } from './notification-response';
import { notificationTarget } from './notification-target';
import { NotificationType } from './notification-type';

describe('notificationTarget', () => {
  const notification = (values: Partial<NotificationResponse>): NotificationResponse => ({
    id: 1,
    type: NotificationType.ALERT_FIRED,
    title: 'title',
    content: 'content',
    networkId: 5,
    deviceId: 3,
    taskId: 7,
    conditionType: AlertConditionType.CONSECUTIVE_FAILURES,
    createdAt: '2026-12-20T10:00:00Z',
    readAt: null,
    ...values,
  });

  it('opens the alerts of the task', () => {
    expect(notificationTarget(notification({}))).toEqual({
      path: '/console/alerts',
      queryParams: { deviceId: 3, taskId: 7 },
    });
  });

  it('opens the metrics of the task for an AI anomaly', () => {
    const target = notificationTarget(
      notification({ conditionType: AlertConditionType.AI_ANOMALY, deviceId: null }),
    );

    expect(target).toEqual({ path: '/console/metrics', queryParams: { taskId: 7 } });
  });

  it('opens discovery and agent pages', () => {
    expect(notificationTarget(notification({ type: NotificationType.SCAN_FINISHED }))?.path).toBe(
      '/console/discovery',
    );
    expect(notificationTarget(notification({ type: NotificationType.AGENT_OFFLINE }))?.path).toBe(
      '/console/agent',
    );
  });

  it('has no page for the welcome notification', () => {
    expect(notificationTarget(notification({ type: NotificationType.WELCOME }))).toBeNull();
  });
});
