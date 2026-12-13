export type QuickStartStepId =
  | 'CREATE_NETWORK'
  | 'CREATE_AGENT'
  | 'INSTALL_AGENT'
  | 'ADD_DEVICE'
  | 'ADD_TASK'
  | 'OPEN_DASHBOARD';

export interface QuickStartResponse {
  hidden: boolean;
  completedSteps: QuickStartStepId[];
}

export interface QuickStartStep {
  id: QuickStartStepId;
  title: string;
  link: string;
  done: boolean;
}
