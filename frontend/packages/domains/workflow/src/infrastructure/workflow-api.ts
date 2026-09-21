import type { ApiRequest } from "@workspace/commons/transport";
import { toQueryString } from "@workspace/commons/utils/query";
import type { PageResult } from "@workspace/domains-common/domain";
import type { WorkflowDefinition, WorkflowInstance, WorkflowRunResult } from "../domain";
import type {
  ApproveWorkflowNodePayload,
  CreateWorkflowDefinitionPayload,
  UpdateWorkflowDefinitionPayload,
  WorkflowDefinitionPageQuery,
  WorkflowInstancePageQuery,
} from "../application";

export function createWorkflowApi(request: ApiRequest) {
  return {
    fetchDefinitions: (query?: WorkflowDefinitionPageQuery) =>
      request<PageResult<WorkflowDefinition>>(
        `/workflow/definitions${toQueryString({
          page: query?.page ?? 1,
          size: query?.size ?? 20,
          ...(query?.keyword ? { keyword: query.keyword } : {}),
          ...(query?.status ? { status: query.status } : {}),
        })}`,
      ),
    createDefinition: (payload: CreateWorkflowDefinitionPayload) =>
      request<WorkflowDefinition>("/workflow/definitions", {
        method: "POST",
        body: JSON.stringify(payload),
      }),
    updateDefinition: (id: string, payload: UpdateWorkflowDefinitionPayload) =>
      request<WorkflowDefinition>(`/workflow/definitions/${id}`, {
        method: "PUT",
        body: JSON.stringify(payload),
      }),
    deleteDefinition: async (id: string) => {
      await request<void>(`/workflow/definitions/${id}`, { method: "DELETE" });
    },
    publishDefinition: (id: string) =>
      request<WorkflowDefinition>(`/workflow/definitions/${id}/publish`, { method: "POST" }),
    disableDefinition: (id: string) =>
      request<WorkflowDefinition>(`/workflow/definitions/${id}/disable`, { method: "POST" }),
    runDefinition: (id: string) =>
      request<WorkflowRunResult>(`/workflow/definitions/${id}/run`, { method: "POST" }),
    fetchInstances: (query?: WorkflowInstancePageQuery) =>
      request<PageResult<WorkflowInstance>>(
        `/workflow/instances${toQueryString({
          page: query?.page ?? 1,
          size: query?.size ?? 20,
          ...(query?.code ? { code: query.code } : {}),
          ...(query?.status ? { status: query.status } : {}),
        })}`,
      ),
    fetchInstance: (id: string) => request<WorkflowInstance>(`/workflow/instances/${id}`),
    cancelInstance: (id: string) => request<WorkflowInstance>(`/workflow/instances/${id}/cancel`, { method: "POST" }),
    resumeInstance: (id: string) => request<WorkflowInstance>(`/workflow/instances/${id}/resume`, { method: "POST" }),
    approveNode: (instanceId: string, nodeKey: string, payload: ApproveWorkflowNodePayload) =>
      request<WorkflowInstance>(
        `/workflow/instances/${instanceId}/nodes/${nodeKey}/approve${toQueryString({
          approve: String(payload.approve),
          ...(payload.comment ? { comment: payload.comment } : {}),
        })}`,
        { method: "POST" },
      ),
  };
}

export type WorkflowApi = ReturnType<typeof createWorkflowApi>;