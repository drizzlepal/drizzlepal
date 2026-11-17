// Tool API - composition root: binds the transport-agnostic request
// definitions (@workspace/domains-tool/infrastructure) to the Next.js
// server transport (serverFetch). Also resolves `att:<id>` icon references to
// presigned URLs for the tools grid.

"use server";

import { createToolApi } from "@workspace/domains-tool/infrastructure";
import type { Tool, ToolCategory } from "@workspace/domains-tool/domain";
import type { ToolQuery } from "@workspace/domains-tool/application";
import { ApiError } from "@workspace/commons/errors";
import { serverFetch } from "./server/fetch";
import { resolveToolIconRef, uploadToolIcon } from "./server/tool-assets";

const api = createToolApi(serverFetch);

export const executeTool = api.executeTool;
export const fetchToolTagTree = api.fetchToolTagTree;
export const fetchAdminToolPage = api.fetchAdminToolPage;
export const fetchAdminToolById = api.fetchAdminToolById;
export const createTool = api.createTool;
export const updateTool = api.updateTool;
export const deleteAdminTool = api.deleteAdminTool;

/** 上传工具图标文件（内容附件），返回 `att:<attachmentId>` 引用与预签名直链。 */
export async function uploadToolIconAction(file: File): Promise<{
  attachmentId: string;
  url: string;
}> {
  return uploadToolIcon(file);
}

/** 工具 + 已解析的图标直链（供工具箱卡片直接渲染）。 */
export interface ToolWithIcon extends Tool {
  iconUrl?: string | null;
}

/**
 * 分页查询工具，并把 `att:<id>` 图标引用解析为预签名直链。
 *
 * 这是唯一的查询入口（RSC 首屏、客户端筛选重查、加载更多共用），因此图标
 * 解析必须放在这里——否则客户端重查会把首屏带 iconUrl 的记录覆盖掉，
 * 自定义图标就会退化成内置图标。
 */
export async function fetchToolPage(query?: {
  page?: number;
  size?: number;
  keyword?: string;
  category?: ToolCategory | "";
  tagIds?: string[];
}): Promise<{ records: ToolWithIcon[]; total: number }> {
  const options: ToolQuery | undefined = query
    ? {
        page: query.page,
        size: query.size,
        keyword: query.keyword,
        category: query.category,
        tagIds: query.tagIds,
      }
    : undefined;
  let result;
  try {
    result = await api.fetchToolPage(options);
  } catch (error) {
    // 工具列表需要 api.tools.page（工具箱内还要求标签下拉的 api.admin.tags.all）。
    // 授权不足时降级为空列表，由页面展示空态，而不是让整页 500。
    if (error instanceof ApiError && error.status === 403) {
      return { records: [], total: 0 };
    }
    throw error;
  }
  const records = await Promise.all(
    result.records.map(async (tool) => ({
      ...tool,
      iconUrl: await resolveToolIconRef(tool.icon),
    })),
  );
  return { records, total: result.total };
}

// 注意：本文件是 "use server" 组合根，只允许导出 async server action 与
// `export type`。同步纯函数（如 toToolUpdatePayload）若在此重导出，会被 Next
// 注册成 server action，客户端调用将返回 Promise 而非值——把它直接传给
// updateTool 会让服务端 `JSON.stringify(Promise)` 得到 `{}`，后端按空 body
// 更新（tagIds=null → 清空标签）。同步转换函数请直接从
// `@workspace/domains-tool/application` 导入。

export type { Tool, ToolCategory, ToolTagTreeNode } from "@workspace/domains-tool/domain";

export type {
  ToolCreatePayload,
  ToolExecuteResult,
  ToolFormState,
  ToolPageResponse,
  ToolQuery,
  ToolUpdatePayload,
} from "@workspace/domains-tool/application";
