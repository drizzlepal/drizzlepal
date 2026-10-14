// Tool application layer - command / query DTOs and form use-case logic that
// bound the tool domain to HTTP contracts and UI form state.

import type { Tool, ToolCategory, ToolTag } from "../domain";

export interface ToolPageResponse {
  records: Tool[];
  total: number;
  page: number;
  size: number;
}

export interface ToolQuery {
  page?: number;
  size?: number;
  keyword?: string;
  category?: ToolCategory | "";
  tagIds?: string[];
}

export interface ToolExecuteResult {
  code: string;
  result: Record<string, unknown>;
}

export interface ToolCreatePayload {
  code: string;
  name: string;
  description?: string;
  category?: ToolCategory;
  icon?: string | null;
  enabled?: boolean;
  sortOrder?: number;
  tagIds?: string[];
}

export interface ToolUpdatePayload {
  name?: string;
  description?: string;
  category?: ToolCategory;
  icon?: string | null;
  enabled?: boolean;
  sortOrder?: number;
  tagIds?: string[];
}

// ============ Tool admin form ============

export interface ToolFormState {
  code: string;
  name: string;
  description: string;
  category: ToolCategory;
  icon: string;
  enabled: boolean;
  sortOrder: number;
  tagIds: string[];
}

export const EMPTY_TOOL_FORM: ToolFormState = {
  code: "",
  name: "",
  description: "",
  category: "ENCODING",
  icon: "",
  enabled: true,
  sortOrder: 0,
  tagIds: [],
};

export function toToolFormState(tool: Tool): ToolFormState {
  return {
    code: tool.code,
    name: tool.name,
    description: tool.description ?? "",
    category: tool.category,
    icon: tool.icon ?? "",
    enabled: tool.enabled,
    sortOrder: tool.sortOrder ?? 0,
    tagIds: tool.tags?.map((tag) => tag.id) ?? [],
  };
}

export function toToolCreatePayload(form: ToolFormState): ToolCreatePayload {
  return {
    code: form.code.trim(),
    name: form.name.trim(),
    description: form.description.trim() || undefined,
    category: form.category,
    icon: form.icon.trim() || null,
    enabled: form.enabled,
    sortOrder: form.sortOrder,
    tagIds: form.tagIds.length > 0 ? form.tagIds : undefined,
  };
}

export function toToolUpdatePayload(form: ToolFormState): ToolUpdatePayload {
  return {
    name: form.name.trim(),
    description: form.description.trim() || undefined,
    category: form.category,
    icon: form.icon.trim() || null,
    enabled: form.enabled,
    sortOrder: form.sortOrder,
    tagIds: form.tagIds.length > 0 ? form.tagIds : undefined,
  };
}

export type { Tool, ToolCategory, ToolTag };
