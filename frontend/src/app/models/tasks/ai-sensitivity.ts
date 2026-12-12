export enum AiSensitivity {
  LOW = 'LOW',
  MEDIUM = 'MEDIUM',
  HIGH = 'HIGH',
}

export const AI_SENSITIVITY_LABELS: Record<AiSensitivity, string> = {
  [AiSensitivity.LOW]: 'Low',
  [AiSensitivity.MEDIUM]: 'Medium',
  [AiSensitivity.HIGH]: 'High',
};

export const AI_SENSITIVITY_DESCRIPTIONS: Record<AiSensitivity, string> = {
  [AiSensitivity.LOW]: 'Few anomalies, almost always real problems.',
  [AiSensitivity.MEDIUM]: 'Balance between missed problems and false anomalies.',
  [AiSensitivity.HIGH]: 'Catches small changes early, but some anomalies can be false.',
};
