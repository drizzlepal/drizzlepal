// Content API module - personal content domain (/api/contents)
// Backend: backend/domains/content .../controller/*.java
//
// "use server": runs on the Next.js server using the httpOnly session cookie.
// 内容域只有个人接口（读写当前登录用户的内容），无 admin 级接口。

"use server";

import type {
  Content,
  ContentPageResponse,
  ContentPayload,
  ContentQuery,
  ContentRevision,
  ContentTagTreeNode,
  ContentUpdatePayload,
  ShareResponse,
} from "./models";
import { serverFetch, toQueryString } from "./server/fetch";

export type {
  Content,
  ContentPageResponse,
  ContentPayload,
  ContentQuery,
  ContentRevision,
  ContentTagTreeNode,
  ContentUpdatePayload,
  ShareResponse,
};

export async function fetchContentPage(
  query?: ContentQuery,
): Promise<ContentPageResponse> {
  return serverFetch<ContentPageResponse>(
    `/api/contents${toQueryString({
      page: query?.page ?? 1,
      size: query?.size ?? 20,
      ...(query?.keyword ? { keyword: query.keyword } : {}),
      ...(query?.type ? { type: query.type } : {}),
      ...(query?.tagIds?.length ? { tagIds: query.tagIds.join(",") } : {}),
      ...(query?.search ? { search: query.search } : {}),
    })}`,
  );
}

export async function fetchContentTagTree(): Promise<ContentTagTreeNode[]> {
  return serverFetch<ContentTagTreeNode[]>(`/api/contents/tags/tree`);
}

export async function fetchContentById(id: string): Promise<Content> {
  return serverFetch<Content>(`/api/contents/${id}`);
}

export async function createContent(
  payload: ContentPayload,
): Promise<Content> {
  return serverFetch<Content>("/api/contents", {
    method: "POST",
    body: JSON.stringify(payload),
  });
}

export async function updateContent(
  id: string,
  payload: ContentUpdatePayload,
): Promise<Content> {
  return serverFetch<Content>(`/api/contents/${id}`, {
    method: "PUT",
    body: JSON.stringify(payload),
  });
}

export async function deleteContent(id: string): Promise<void> {
  await serverFetch<void>(`/api/contents/${id}`, { method: "DELETE" });
}

export async function createContentShare(id: string): Promise<ShareResponse> {
  return serverFetch<ShareResponse>(`/api/contents/${id}/shares`, {
    method: "POST",
  });
}

export async function fetchContentRevisions(
  id: string,
): Promise<ContentRevision[]> {
  return serverFetch<ContentRevision[]>(`/api/contents/${id}/revisions`);
}

export async function revertContentRevision(
  id: string,
  revNo: number,
): Promise<Content> {
  return serverFetch<Content>(`/api/contents/${id}/revisions/${revNo}/revert`, {
    method: "POST",
  });
}
