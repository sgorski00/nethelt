import { TaskType } from './task-type';
import { AiSensitivity } from './ai-sensitivity';
import { MonitoringTaskConfigurationRequest } from './monitoring-task-configuration-request';

export interface MonitoringTaskCreateRequest {
  type: TaskType;
  intervalSeconds: number;
  configuration: MonitoringTaskConfigurationRequest;
}

export interface MonitoringTaskUpdateRequest {
  intervalSeconds: number;
  configuration: MonitoringTaskConfigurationRequest;
}

export interface MonitoringTaskAiAnalysisRequest {
  sensitivity: AiSensitivity;
  notifyOnAnomaly: boolean;
}
