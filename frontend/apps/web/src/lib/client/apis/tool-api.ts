// Tool API - composition root: binds the transport-agnostic request
// definitions (@workspace/domains-tool/infrastructure) to the Next.js server
// transport (serverFetch), routed through the centralized Server Action error
// middleware.

import { createServerApiClient } from "../api-client";

const api = createServerApiClient<typeof import("../../server/api/domains/tool-api")>("tool");

export const executeTool = api.executeTool;
export const fetchToolTagTree = api.fetchToolTagTree;
export const fetchAdminToolPage = api.fetchAdminToolPage;
export const fetchAdminToolById = api.fetchAdminToolById;
export const createTool = api.createTool;
export const updateTool = api.updateTool;
export const deleteAdminTool = api.deleteAdminTool;
export const uploadToolIconAction = api.uploadToolIconAction;
export const fetchToolPage = api.fetchToolPage;

// 注意：组合根只导出异步 API 调用；同步纯函数（如 toToolUpdatePayload）
// 请直接从 `@workspace/domains-tool/application` 导入。

export type { ToolWithIcon } from "../../server/api/domains/tool-api";
export type { Tool, ToolCategory, ToolTagTreeNode } from "@workspace/domains-tool/domain";

export type {
  ToolCreatePayload,
  ToolExecuteResult,
  ToolFormState,
  ToolPageResponse,
  ToolQuery,
  ToolUpdatePayload,
} from "@workspace/domains-tool/application";
