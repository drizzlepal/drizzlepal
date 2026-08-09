import type { PageResult, Tag, TagCategory, TagCategoryTreeNode } from "./models";
import { axiosClient } from "./client";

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
  const response = await axiosClient.get<PageResult<TagCategory>>("/admin/tag-categories", {
    params: pageParams(query),
  });
  return response.data;
}

export async function fetchTagCategoryTree(): Promise<TagCategoryTreeNode[]> {
  const response = await axiosClient.get<TagCategoryTreeNode[]>("/admin/tag-categories/tree");
  return response.data;
}

export async function createTagCategory(
  payload: CreateTagCategoryPayload,
): Promise<TagCategory> {
  const response = await axiosClient.post<TagCategory>("/admin/tag-categories", payload);
  return response.data;
}

export async function updateTagCategory(
  id: string,
  payload: UpdateTagCategoryPayload,
): Promise<TagCategory> {
  const response = await axiosClient.put<TagCategory>(`/admin/tag-categories/${id}`, payload);
  return response.data;
}

export async function deleteTagCategory(id: string): Promise<void> {
  await axiosClient.delete(`/admin/tag-categories/${id}`);
}

export interface CreateTagPayload {
  name: string;
  categoryId: string;
  color?: string | null;
  description?: string | null;
}

export type UpdateTagPayload = CreateTagPayload;

export async function fetchTags(query?: TagPageQuery): Promise<PageResult<Tag>> {
  const response = await axiosClient.get<PageResult<Tag>>("/admin/tags", {
    params: pageParams(query),
  });
  return response.data;
}

export async function createTag(payload: CreateTagPayload): Promise<Tag> {
  const response = await axiosClient.post<Tag>("/admin/tags", payload);
  return response.data;
}

export async function updateTag(id: string, payload: UpdateTagPayload): Promise<Tag> {
  const response = await axiosClient.put<Tag>(`/admin/tags/${id}`, payload);
  return response.data;
}

export async function deleteTag(id: string): Promise<void> {
  await axiosClient.delete(`/admin/tags/${id}`);
}
