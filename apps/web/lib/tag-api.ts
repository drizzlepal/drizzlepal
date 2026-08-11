// Tag API module - admin tag / tag-category management
// "use server": runs on the Next.js server using the httpOnly session cookie.

"use server";

import type { PageResult, Tag, TagCategory, TagCategoryTreeNode } from "./models";
import { serverFetch, toQueryString } from "./server/fetch";

export type { Tag, TagCategory, TagCategoryTreeNode, PageResult };

export interface TagPageQuery {
  page?: number;
  size?: number;
  keyword?: string;
  categoryId?: string;
}

function pageParams(query?: TagPageQuery) {
  return {
    page: query?.page ?? 1,
    size: query?.size ?? 20,
    ...(query?.keyword ? { keyword: query.keyword } : {}),
    ...(query?.categoryId ? { categoryId: query.categoryId } : {}),
  };
}

export interface CreateTagCategoryPayload {
  name: string;
  parentId?: string | null;
  sort?: number;
  description?: string | null;
}

export type UpdateTagCategoryPayload = CreateTagCategoryPayload;

export async function fetchTagCategories(
  query?: Omit<TagPageQuery, "categoryId">,
): Promise<PageResult<TagCategory>> {
  return serverFetch<PageResult<TagCategory>>(
    `/admin/tag-categories${toQueryString(pageParams(query))}`,
  );
}

export async function fetchTagCategoryTree(): Promise<TagCategoryTreeNode[]> {
  return serverFetch<TagCategoryTreeNode[]>("/admin/tag-categories/tree");
}

export async function createTagCategory(
  payload: CreateTagCategoryPayload,
): Promise<TagCategory> {
  return serverFetch<TagCategory>("/admin/tag-categories", {
    method: "POST",
    body: JSON.stringify(payload),
  });
}

export async function updateTagCategory(
  id: string,
  payload: UpdateTagCategoryPayload,
): Promise<TagCategory> {
  return serverFetch<TagCategory>(`/admin/tag-categories/${id}`, {
    method: "PUT",
    body: JSON.stringify(payload),
  });
}

export async function deleteTagCategory(id: string): Promise<void> {
  await serverFetch<void>(`/admin/tag-categories/${id}`, { method: "DELETE" });
}

export interface CreateTagPayload {
  name: string;
  categoryId: string;
  color?: string | null;
  description?: string | null;
}

export type UpdateTagPayload = CreateTagPayload;

export async function fetchTags(query?: TagPageQuery): Promise<PageResult<Tag>> {
  return serverFetch<PageResult<Tag>>(`/admin/tags${toQueryString(pageParams(query))}`);
}

export async function createTag(payload: CreateTagPayload): Promise<Tag> {
  return serverFetch<Tag>("/admin/tags", {
    method: "POST",
    body: JSON.stringify(payload),
  });
}

export async function updateTag(id: string, payload: UpdateTagPayload): Promise<Tag> {
  return serverFetch<Tag>(`/admin/tags/${id}`, {
    method: "PUT",
    body: JSON.stringify(payload),
  });
}

export async function deleteTag(id: string): Promise<void> {
  await serverFetch<void>(`/admin/tags/${id}`, { method: "DELETE" });
}
