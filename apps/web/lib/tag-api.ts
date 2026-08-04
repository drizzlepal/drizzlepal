// Tag API module with axios

import type { Tag, TagCategory, TagFilter, TagListResponse } from "./models";
import { axiosClient } from "./client";
import { validateColor } from "./color-validator";

// Re-export types for backward compatibility
export type { Tag, TagCategory, TagFilter, TagListResponse };
export { tagColors, categoryOptions } from "./models";

/**
 * Custom error class for tag API errors
 */
export class TagApiError extends Error {
  constructor(message: string) {
    super(message);
    this.name = "TagApiError";
  }
}

// ============ Tag Categories API ============

/**
 * Fetch tag categories with optional filters
 */
export async function fetchTagCategories(
  filter?: TagFilter,
): Promise<TagListResponse> {
  const response = await axiosClient.get<TagListResponse>("/tag-categories", {
    params: filter,
  });
  return response.data;
}

/**
 * Get tag category by ID
 */
export interface TagCategoryWithTags {
  id: string;
  name: string;
  slug: string;
  description?: string;
  color?: string;
  parentId?: string;
  tags: Tag[];
}

/**
 * Create a new tag category
 */
export async function createTagCategory(
  category: Omit<TagCategory, "id" | "createdAt" | "updatedAt">,
): Promise<TagCategory> {
  // Validate color
  const colorError = validateColor(category.color);
  if (colorError) {
    throw new TagApiError(colorError);
  }

  const response = await axiosClient.post<TagCategory>(
    "/tag-categories",
    category,
  );
  return response.data;
}

/**
 * Update an existing tag category
 */
export async function updateTagCategory(
  id: string,
  updates: {
    name?: string;
    slug?: string;
    description?: string;
    color?: string;
    parentId?: string | null;
  },
): Promise<TagCategory> {
  // Validate color if provided
  if (updates.color) {
    const colorError = validateColor(updates.color);
    if (colorError) {
      throw new TagApiError(colorError);
    }
  }

  const response = await axiosClient.patch<TagCategory>(
    `/tag-categories/${id}`,
    updates,
  );
  return response.data;
}

/**
 * Delete a tag category
 */
export async function deleteTagCategory(id: string): Promise<void> {
  await axiosClient.delete(`/tag-categories/${id}`);
}

// ============ Tags API ============

/**
 * Fetch tags with optional filters
 */
export async function fetchTags(filter?: TagFilter): Promise<TagListResponse> {
  const response = await axiosClient.get<TagListResponse>("/tags", {
    params: filter,
  });
  return response.data;
}

export async function checkTagsExist(ids: string[]): Promise<string[]> {
  const response = await axiosClient.get<string[]>("/tags/batch/exists", {
    params: { ids },
  });
  return response.data;
}

export async function createTag(
  tag: Omit<Tag, "id" | "createdAt" | "updatedAt">,
): Promise<Tag> {
  // Validate color
  const colorError = validateColor(tag.color);
  if (colorError) {
    throw new TagApiError(colorError);
  }

  const response = await axiosClient.post<Tag>("/tags", tag);
  return response.data;
}

/**
 * Update an existing tag
 */
export async function updateTag(
  id: string,
  updates: {
    name?: string;
    slug?: string;
    categoryId?: string;
    categoryName?: string;
    color?: string;
  },
): Promise<Tag> {
  // Validate color if provided
  if (updates.color) {
    const colorError = validateColor(updates.color);
    if (colorError) {
      throw new TagApiError(colorError);
    }
  }

  const response = await axiosClient.patch<Tag>(`/tags/${id}`, updates);
  return response.data;
}

/**
 * Delete a tag
 */
export async function deleteTag(id: string): Promise<void> {
  await axiosClient.delete(`/tags/${id}`);
}
