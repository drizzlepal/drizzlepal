// Content infrastructure - HTTP request definitions for the personal content
// domain (/api/contents). 内容域只有个人接口（读写当前登录用户的内容），无
// admin 级接口。Backend: domains/content controller/*.

import type { ApiRequest } from "@workspace/commons/transport";
import { toQueryString } from "@workspace/commons/utils/query";
import type {
  Content,
  ContentAttachment,
  ContentRevision,
  ContentTagTreeNode,
} from "../domain";
import type {
  AttachmentPageResponse,
  AttachmentQuery,
  ContentPageResponse,
  ContentPayload,
  ContentQuery,
  ContentReindexResult,
  ContentUpdatePayload,
  ShareResponse,
} from "../application";

export function createContentApi(request: ApiRequest) {
  return {
    fetchContentPage: (query?: ContentQuery) =>
      request<ContentPageResponse>(
        `/api/contents${toQueryString({
          page: query?.page ?? 1,
          size: query?.size ?? 20,
          ...(query?.keyword ? { keyword: query.keyword } : {}),
          ...(query?.type ? { type: query.type } : {}),
          ...(query?.tagIds?.length ? { tagIds: query.tagIds.join(",") } : {}),
          ...(query?.search ? { search: "true" } : {}),
          ...(query?.scope ? { scope: query.scope } : {}),
          ...(query?.withBody === false ? { withBody: "false" } : {}),
          ...(query?.sort && query.sort !== "HEAT" ? { sort: query.sort } : {}),
        })}`,
      ),

    fetchContentTagTree: () => request<ContentTagTreeNode[]>("/api/contents/tags/tree"),

    /** 全量重建内容全文索引：ES 重新写入全部内容文档（超管权限）。 */
    reindexContentIndex: async () => {
      const result = await request<{ indexed?: number } | ContentReindexResult | null>(
        "/api/contents/reindex",
        { method: "POST" },
      );
      // 平铺 {indexed} 与 {success,data} 包裹两种形态统一归一
      return { indexed: result?.indexed ?? 0 } satisfies ContentReindexResult;
    },

    fetchContentById: (id: string) => request<Content>(`/api/contents/${id}`),

    createContent: (payload: ContentPayload, idempotencyKey?: string) => {
      const init: RequestInit = {
        method: "POST",
        body: JSON.stringify(payload),
      };
      if (idempotencyKey) {
        init.headers = { "Idempotency-Key": idempotencyKey };
      }
      return request<Content>("/api/contents", init);
    },

    updateContent: (id: string, payload: ContentUpdatePayload) =>
      request<Content>(`/api/contents/${id}`, {
        method: "PUT",
        body: JSON.stringify(payload),
      }),

    deleteContent: async (id: string) => {
      await request<void>(`/api/contents/${id}`, { method: "DELETE" });
    },

    publishContent: (id: string) =>
      request<Content>(`/api/contents/${id}/publish`, {
        method: "POST",
      }),

    unpublishContent: (id: string) =>
      request<Content>(`/api/contents/${id}/unpublish`, {
        method: "POST",
      }),

    archiveContent: (id: string) =>
      request<Content>(`/api/contents/${id}/archive`, {
        method: "POST",
      }),

    unarchiveContent: (id: string) =>
      request<Content>(`/api/contents/${id}/unarchive`, {
        method: "POST",
      }),

    fetchContentAttachments: (id: string) =>
      request<ContentAttachment[]>(`/api/contents/${id}/attachments`),

    uploadContentAttachment: (id: string, file: File) => {
      const formData = new FormData();
      formData.append("file", file);
      return request<ContentAttachment>(`/api/contents/${id}/attachments`, {
        method: "POST",
        body: formData,
      });
    },

    fetchContentAttachmentUrl: (id: string, attachmentId: string) =>
      request<ContentAttachment>(`/api/contents/${id}/attachments/${attachmentId}/url`),

    deleteContentAttachment: async (id: string, attachmentId: string) => {
      await request<void>(`/api/contents/${id}/attachments/${attachmentId}`, {
        method: "DELETE",
      });
    },

    archiveContentAttachment: (id: string, attachmentId: string) =>
      request<void>(`/api/contents/${id}/attachments/${attachmentId}/archive`, {
        method: "POST",
      }),

    restoreContentAttachment: (id: string, attachmentId: string) =>
      request<void>(`/api/contents/${id}/attachments/${attachmentId}/restore`, {
        method: "POST",
      }),

    purgeContentAttachment: (id: string, attachmentId: string) =>
      request<void>(`/api/contents/${id}/attachments/${attachmentId}/purge`, {
        method: "DELETE",
      }),

    fetchAllContentAttachments: (query?: AttachmentQuery) =>
      request<AttachmentPageResponse>(
        `/api/admin/contents/attachments${toQueryString({
          page: query?.page ?? 1,
          size: query?.size ?? 20,
          ...(query?.keyword ? { keyword: query.keyword } : {}),
          ...(query?.kind ? { kind: query.kind } : {}),
          ...(query?.archived != null ? { archived: String(query.archived) } : {}),
          ...(query?.sortBy ? { sortBy: query.sortBy } : {}),
          ...(query?.asc != null ? { asc: String(query.asc) } : {}),
        })}`,
      ),

    purgeArchivedContentAttachments: () =>
      request<{ count?: number }>(`/api/admin/contents/attachments/purge`, {
        method: "POST",
      }),

    createContentShare: (id: string) =>
      request<ShareResponse>(`/api/contents/${id}/shares`, {
        method: "POST",
      }),

    fetchSharedContent: (token: string) =>
      request<Content>(`/api/public/share/${token}`, {
        token: null,
      }),

    fetchContentRevisions: (id: string) =>
      request<ContentRevision[]>(`/api/contents/${id}/revisions`),

    revertContentRevision: (id: string, revNo: number) =>
      request<Content>(`/api/contents/${id}/revisions/${revNo}/revert`, {
        method: "POST",
      }),
  };
}

export type {
  Content,
  ContentAttachment,
  ContentRevision,
  ContentTagTreeNode,
  ContentReindexResult,
  AttachmentPageResponse,
  AttachmentQuery,
};
