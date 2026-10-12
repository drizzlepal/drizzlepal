// Tag application layer - command / query DTOs and form use-case logic that
// bound the tag domain to HTTP contracts and UI form state. No transport calls.

import { ROOT_VALUE } from "../domain";

export interface TagPageQuery {
  page?: number;
  size?: number;
  keyword?: string;
  categoryId?: string;
}

// ============ Tag commands ============

export interface CreateTagCategoryPayload {
  name: string;
  parentId?: string | null;
  sort?: number;
  description?: string | null;
}

export interface UpdateTagCategoryPayload {
  name: string;
  parentId?: string | null;
  sort?: number;
  description?: string | null;
}

export interface CreateTagPayload {
  name: string;
  slug?: string | null;
  categoryIds: string[];
  color?: string | null;
  description?: string | null;
  aliases?: string[] | null;
}

export interface UpdateTagPayload {
  name: string;
  slug?: string | null;
  categoryIds: string[];
  color?: string | null;
  description?: string | null;
  aliases?: string[] | null;
}

export interface MergeTagPayload {
  sourceId: string;
  targetId: string;
}

// ============ Tag form ============

export interface TagFormState {
  name: string;
  slug: string;
  categoryIds: string[];
  color: string;
  description: string;
  aliases: string;
}

export const EMPTY_TAG_FORM: TagFormState = {
  name: "",
  slug: "",
  categoryIds: [],
  color: "",
  description: "",
  aliases: "",
};

/** 把别名文本（每行一个，或逗号分隔）解析为去空去重的别名数组。 */
export function parseAliases(value: string): string[] {
  const seen = new Set<string>();
  const result: string[] = [];
  for (const raw of value.split(/[\n,]/)) {
    const item = raw.trim();
    if (!item || seen.has(item)) continue;
    seen.add(item);
    result.push(item);
  }
  return result;
}

// ============ Tag category form ============

export interface CategoryFormState {
  name: string;
  parentId: string;
  sort: string;
  description: string;
}

export const EMPTY_CATEGORY_FORM: CategoryFormState = {
  name: "",
  parentId: ROOT_VALUE,
  sort: "0",
  description: "",
};
