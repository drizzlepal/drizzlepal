// Tag infrastructure - HTTP request definitions for admin tag / tag-category
// endpoints. Transport-agnostic. Backend: domains/tag controller/admin/*.

import type { ApiRequest } from "@workspace/commons/transport";
import { toQueryString } from "@workspace/commons/utils/query";
import type { PageResult } from "@workspace/domains-common/domain";
import type { Tag, TagCategory, TagCategoryTreeNode } from "../domain";
import type {
  CreateTagCategoryPayload,
  CreateTagPayload,
  MergeTagPayload,
  TagPageQuery,
  UpdateTagCategoryPayload,
  UpdateTagPayload,
} from "../application";

function pageParams(query?: TagPageQuery) {
  return {
    page: query?.page ?? 1,
    size: query?.size ?? 20,
    ...(query?.keyword ? { keyword: query.keyword } : {}),
    ...(query?.categoryId ? { categoryId: query.categoryId } : {}),
  };
}

export function createTagApi(request: ApiRequest) {
  return {
    fetchTagCategories: (query?: Omit<TagPageQuery, "categoryId">) =>
      request<PageResult<TagCategory>>(
        `/admin/tag-categories${toQueryString(pageParams(query))}`,
      ),

    fetchTagCategoryTree: () =>
      request<TagCategoryTreeNode[]>("/admin/tag-categories/tree"),

    createTagCategory: (payload: CreateTagCategoryPayload) =>
      request<TagCategory>("/admin/tag-categories", {
        method: "POST",
        body: JSON.stringify(payload),
      }),

    updateTagCategory: (id: string, payload: UpdateTagCategoryPayload) =>
      request<TagCategory>(`/admin/tag-categories/${id}`, {
        method: "PUT",
        body: JSON.stringify(payload),
      }),

    deleteTagCategory: async (id: string) => {
      await request<void>(`/admin/tag-categories/${id}`, { method: "DELETE" });
    },

    fetchTags: (query?: TagPageQuery) =>
      request<PageResult<Tag>>(`/admin/tags${toQueryString(pageParams(query))}`),

    fetchTag: (id: string) => request<Tag>(`/admin/tags/${id}`),

    createTag: (payload: CreateTagPayload) =>
      request<Tag>("/admin/tags", {
        method: "POST",
        body: JSON.stringify(payload),
      }),

    updateTag: (id: string, payload: UpdateTagPayload) =>
      request<Tag>(`/admin/tags/${id}`, {
        method: "PUT",
        body: JSON.stringify(payload),
      }),

    deleteTag: async (id: string) => {
      await request<void>(`/admin/tags/${id}`, { method: "DELETE" });
    },

    mergeTags: (payload: MergeTagPayload) =>
      request<Tag>("/admin/tags/merge", {
        method: "POST",
        body: JSON.stringify(payload),
      }),
  };
}
