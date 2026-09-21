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
  categoryId: string;
  color?: string | null;
  description?: string | null;
}

export interface UpdateTagPayload {
  name: string;
  categoryId: string;
  color?: string | null;
  description?: string | null;
}

// ============ Tag form ============

export interface TagFormState {
  name: string;
  categoryId: string;
  color: string;
  description: string;
}

export const EMPTY_TAG_FORM: TagFormState = {
  name: "",
  categoryId: "",
  color: "",
  description: "",
};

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
