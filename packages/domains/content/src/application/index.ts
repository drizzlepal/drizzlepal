// Content application layer - command / query DTOs and form use-case logic
// that bound the content domain to HTTP contracts and UI form state.

import type {
  Content,
  ContentStatus,
  ContentType,
  ContentVisibility,
} from "../domain";

export interface ContentPayload {
  type: ContentType;
  title: string;
  summary?: string;
  bodyFormat?: string;
  body?: string;
  status?: ContentStatus;
  visibility?: ContentVisibility;
  coverObjectKey?: string;
  tagIds?: string[];
}

export interface ContentUpdatePayload extends ContentPayload {
  changeNote?: string;
}

export interface ContentPageResponse {
  records: Content[];
  total: number;
  page: number;
  size: number;
}

export interface ContentQuery {
  page?: number;
  size?: number;
  keyword?: string;
  type?: ContentType;
  tagIds?: string[];
  search?: boolean;
}

export interface ShareResponse {
  token: string;
  contentId: string;
  expiresAt: string;
  shareUrl: string;
}

// ============ Content form ============

export interface ContentFormState {
  title: string;
  type: ContentType;
  summary: string;
  bodyFormat: string;
  body: string;
  status: ContentStatus;
  visibility: ContentVisibility;
  tagIds: string[];
  changeNote: string;
}

export const EMPTY_FORM: ContentFormState = {
  title: "",
  type: "NOTE",
  summary: "",
  bodyFormat: "MARKDOWN",
  body: "",
  status: "DRAFT",
  visibility: "PRIVATE",
  tagIds: [],
  changeNote: "",
};

export function toFormState(content: Content): ContentFormState {
  return {
    title: content.title,
    type: content.type,
    summary: content.summary ?? "",
    bodyFormat: content.bodyFormat || "MARKDOWN",
    body: content.body ?? "",
    status: content.status ?? "DRAFT",
    visibility: content.visibility ?? "PRIVATE",
    tagIds: content.tags?.map((tag) => tag.id) ?? [],
    changeNote: "",
  };
}

export function toPayload(
  form: ContentFormState,
  editing: boolean,
): ContentUpdatePayload {
  return {
    type: form.type,
    title: form.title.trim(),
    summary: form.summary.trim() || undefined,
    bodyFormat: form.bodyFormat || undefined,
    body: form.body || undefined,
    status: form.status,
    visibility: form.visibility,
    tagIds: form.tagIds.length > 0 ? form.tagIds : undefined,
    ...(editing && form.changeNote.trim()
      ? { changeNote: form.changeNote.trim() }
      : {}),
  };
}
