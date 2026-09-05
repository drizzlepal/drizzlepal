import type {
  SchedulerProviderType,
  TaskDefinition,
  TaskExecution,
  TaskLog,
  TaskType,
} from "../domain";
import type { PageResult } from "@workspace/domains-common/domain";

export interface TaskDefinitionPageQuery {
  page?: number;
  size?: number;
  keyword?: string;
}

export interface TaskExecutionPageQuery {
  page?: number;
  size?: number;
  taskDefinitionCode?: string;
  status?: string;
}

export interface CreateTaskDefinitionPayload {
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
}

export type UpdateTaskDefinitionPayload = CreateTaskDefinitionPayload;

export interface TriggerTaskPayload {
  taskDefinitionCode: string;
  requestJson?: string | null;
  triggerSource?: string;
}

export interface TaskCenterApi {
  fetchTaskDefinitions(query?: TaskDefinitionPageQuery): Promise<PageResult<TaskDefinition>>;
  createTaskDefinition(payload: CreateTaskDefinitionPayload): Promise<TaskDefinition>;
  updateTaskDefinition(id: string, payload: UpdateTaskDefinitionPayload): Promise<TaskDefinition>;
  deleteTaskDefinition(id: string): Promise<void>;
  fetchTaskExecutions(query?: TaskExecutionPageQuery): Promise<PageResult<TaskExecution>>;
  triggerTask(payload: TriggerTaskPayload): Promise<TaskExecution>;
  cancelTask(id: string): Promise<void>;
  fetchTaskLogs(id: string): Promise<TaskLog[]>;
}
