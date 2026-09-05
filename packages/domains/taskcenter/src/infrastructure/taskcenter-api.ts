import type { ApiRequest } from "@workspace/commons/transport";
import { toQueryString } from "@workspace/commons/utils/query";
import type { PageResult } from "@workspace/domains-common/domain";
import type { TaskDefinition, TaskExecution, TaskLog } from "../domain";
import type {
  CreateTaskDefinitionPayload,
  TaskDefinitionPageQuery,
  TaskExecutionPageQuery,
  TriggerTaskPayload,
  UpdateTaskDefinitionPayload,
} from "../application";

export function createTaskCenterApi(request: ApiRequest) {
  return {
    fetchTaskDefinitions: (query?: TaskDefinitionPageQuery) =>
      request<PageResult<TaskDefinition>>(
        `/admin/task-center/definitions${toQueryString({
          page: query?.page ?? 1,
          size: query?.size ?? 20,
          ...(query?.keyword ? { keyword: query.keyword } : {}),
        })}`,
      ),
    createTaskDefinition: (payload: CreateTaskDefinitionPayload) =>
      request<TaskDefinition>("/admin/task-center/definitions", {
        method: "POST",
        body: JSON.stringify(payload),
      }),
    updateTaskDefinition: (id: string, payload: UpdateTaskDefinitionPayload) =>
      request<TaskDefinition>(`/admin/task-center/definitions/${id}`, {
        method: "PUT",
        body: JSON.stringify(payload),
      }),
    deleteTaskDefinition: async (id: string) => {
      await request<void>(`/admin/task-center/definitions/${id}`, { method: "DELETE" });
    },
    fetchTaskExecutions: (query?: TaskExecutionPageQuery) =>
      request<PageResult<TaskExecution>>(
        `/admin/task-center/executions${toQueryString({
          page: query?.page ?? 1,
          size: query?.size ?? 20,
          ...(query?.taskDefinitionCode ? { taskDefinitionCode: query.taskDefinitionCode } : {}),
          ...(query?.status ? { status: query.status } : {}),
        })}`,
      ),
    triggerTask: (payload: TriggerTaskPayload) =>
      request<TaskExecution>("/admin/task-center/executions/trigger", {
        method: "POST",
        body: JSON.stringify(payload),
      }),
    cancelTask: async (id: string) => {
      await request<void>(`/admin/task-center/executions/${id}/cancel`, { method: "POST" });
    },
    fetchTaskLogs: (id: string) => request<TaskLog[]>(`/admin/task-center/executions/${id}/logs`),
  };
}
