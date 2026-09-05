export type TaskType = "MANUAL" | "CRON" | "FIXED_RATE" | "FIXED_DELAY" | "ONCE";
export type TaskExecutionStatus = "PENDING" | "RUNNING" | "SUCCESS" | "FAILED" | "CANCELED" | "TIMEOUT";
export type TaskTriggerSource = "MANUAL" | "SCHEDULED" | "API" | "SYSTEM";
export type SchedulerProviderType = "LOCAL" | "XXL" | "DOLPHIN";
export type TaskLogLevel = "DEBUG" | "INFO" | "WARN" | "ERROR";

export interface TaskDefinition {
  id: string;
  code: string;
  name: string;
  description?: string | null;
  taskType: TaskType;
  cronExpression?: string | null;
  handlerName: string;
  parameterJson?: string | null;
  timeoutSeconds?: number;
  maxRetries?: number;
  retryIntervalSeconds?: number;
  enabled: boolean;
  providerType: SchedulerProviderType;
  providerTaskId?: string | null;
  createdAt?: string;
  updatedAt?: string;
}

export interface TaskExecution {
  id: string;
  taskDefinitionId: string;
  taskDefinitionCode: string;
  triggerSource: TaskTriggerSource;
  status: TaskExecutionStatus;
  requestJson?: string | null;
  resultJson?: string | null;
  errorMessage?: string | null;
  providerExecutionId?: string | null;
  startAt?: string | null;
  endAt?: string | null;
  durationMillis?: number | null;
  retryCount?: number | null;
}

export interface TaskLog {
  id: string;
  taskExecutionId: string;
  level: TaskLogLevel;
  message?: string | null;
  createdAt?: string;
}
