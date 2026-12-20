export type ScheduleType = 'CRON' | 'FIXED_DELAY';
export type JobTrigger = 'SCHEDULE' | 'MANUAL';

export interface ScheduledJob {
  id: string;
  scheduleType: ScheduleType;
  schedule: string;
  running: boolean;
  lastTrigger: JobTrigger | null;
  lastStartedAt: string | null;
  lastFinishedAt: string | null;
}

export const SCHEDULED_JOB_LABELS: Record<string, string> = {
  'agent-availability-check': 'Agent availability check',
  'ai-analysis': 'AI analysis',
  'alert-rule-evaluation': 'Alert rule evaluation',
  'discovery-scan-timeout': 'Discovery scan timeout',
  'error-log-cleanup': 'Error log cleanup',
  'error-log-flush': 'Error log flush',
  'notification-delivery-cleanup': 'Notification delivery cleanup',
  'notification-delivery-retry': 'Notification delivery retry',
  'refresh-token-cleanup': 'Refresh token cleanup',
};

export const JOB_TRIGGER_LABELS: Record<JobTrigger, string> = {
  SCHEDULE: 'Schedule',
  MANUAL: 'Manual',
};
