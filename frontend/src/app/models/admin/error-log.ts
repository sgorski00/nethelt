export interface ErrorLogSummary {
  id: number;
  occurredAt: string;
  logger: string;
  message: string;
  requestMethod: string | null;
  requestPath: string | null;
}

export interface ErrorLog extends ErrorLogSummary {
  stackTrace: string | null;
}

export interface ErrorLogFilter {
  from?: string;
  to?: string;
  search?: string;
}
