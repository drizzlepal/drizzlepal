// Tool infrastructure - HTTP request definitions for user (/tools) + admin
// (/admin/tools) endpoints. Backend: domains/tool controller/*.

import type { ApiRequest } from "@workspace/commons/transport";
import { toQueryString } from "@workspace/commons/utils/query";
import type { Tool, ToolTagTreeNode } from "../domain";
import type {
  ToolCreatePayload,
  ToolExecuteResult,
  ToolPageResponse,
  ToolQuery,
  ToolUpdatePayload,
} from "../application";

export function createToolApi(request: ApiRequest) {
  return {
    // ============ 用户侧工具箱 ============

    fetchToolPage: (query?: ToolQuery) =>
      request<ToolPageResponse>(
        `/tools${toQueryString({
          page: query?.page ?? 1,
          size: query?.size ?? 24,
          ...(query?.keyword ? { keyword: query.keyword } : {}),
          ...(query?.category ? { category: query.category } : {}),
          ...(query?.tagIds?.length ? { tagIds: query.tagIds.join(",") } : {}),
        })}`,
      ),

    executeTool: (code: string, params: Record<string, unknown>) =>
      request<ToolExecuteResult>("/tools/execute", {
        method: "POST",
        body: JSON.stringify({ code, params }),
      }),

    fetchToolTagTree: () => request<ToolTagTreeNode[]>("/tools/tags/tree"),

    // ============ 管理侧工具管理 ============

    fetchAdminToolPage: (query?: ToolQuery) =>
      request<ToolPageResponse>(
        `/admin/tools${toQueryString({
          page: query?.page ?? 1,
          size: query?.size ?? 20,
          ...(query?.keyword ? { keyword: query.keyword } : {}),
          ...(query?.category ? { category: query.category } : {}),
        })}`,
      ),

    fetchAdminToolById: (id: string) => request<Tool>(`/admin/tools/${id}`),

    createTool: (payload: ToolCreatePayload) =>
      request<Tool>("/admin/tools", {
        method: "POST",
        body: JSON.stringify(payload),
      }),

    updateTool: (id: string, payload: ToolUpdatePayload) =>
      request<Tool>(`/admin/tools/${id}`, {
        method: "PUT",
        body: JSON.stringify(payload),
      }),

    deleteAdminTool: async (id: string) => {
      await request<void>(`/admin/tools/${id}`, { method: "DELETE" });
    },
  };
}

export type { Tool, ToolTagTreeNode };
