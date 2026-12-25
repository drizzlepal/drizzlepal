// Content application layer - command / query DTOs and form use-case logic
// that bound the content domain to HTTP contracts and UI form state.

import type { Content, ContentAttachment, ContentType, ContentVisibility } from "../domain";
import {
  CONTENT_TYPE_BODY_FORMATS,
  CONTENT_TYPE_BODY_REQUIRED,
  defaultBodyFormat,
  typeAllowsBody,
} from "../domain";

export interface ContentPayload {
  type: ContentType;
  title: string;
  summary?: string;
  bodyFormat?: string;
  body?: string;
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
  /** 数据范围：public = 全站公开口径（PUBLISHED+PUBLIC，登录/匿名一致），缺省为个人内容。 */
  scope?: "public";
  /**
   * 是否要正文。列表、标签热度聚合这类只要标签/摘要的场景传 false，
   * 后端就不把正文序列化出去（100 条正文约 1.3MB，直接把首页 TTFB 拖到 1 秒）。
   */
  withBody?: boolean;
  /**
   * 公开内容排序策略：HEAT 热度（默认）/ LATEST 最新 /
   * FEYNMAN 费曼学习法（该用户对内容的阅读次数 + 内容标签数之和，需登录，未登录后端回退热度）。
   */
  sort?: "HEAT" | "LATEST" | "FEYNMAN";
}

/** 附件管理页：附件分页查询响应（后端返回 PageResult<AttachmentResponse>）。 */
export interface AttachmentPageResponse {
  records: ContentAttachment[];
  total: number;
  page: number;
  size: number;
}

/** 附件管理页：附件列表查询参数。 */
export interface AttachmentQuery {
  page?: number;
  size?: number;
  keyword?: string;
  kind?: string;
  archived?: boolean;
  sortBy?: "sizeBytes" | "createdAt";
  asc?: boolean;
}

/** 全量重建内容全文索引的响应（管理端运维操作）。 */
export interface ContentReindexResult {
  /** 本次成功索引的内容数 */
  indexed: number;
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
  visibility: "PRIVATE",
  tagIds: [],
  changeNote: "",
};

export function toFormState(content: Content): ContentFormState {
  return {
    title: content.title,
    type: content.type,
    summary: content.summary ?? "",
    bodyFormat:
      content.bodyFormat ||
      (typeAllowsBody(content.type) ? defaultBodyFormat(content.type) : ""),
    body: content.body ?? "",
    visibility: content.visibility ?? "PRIVATE",
    tagIds: content.tags?.map((tag) => tag.id) ?? [],
    changeNote: "",
  };
}

export function toPayload(
  form: ContentFormState,
  editing: boolean,
): ContentUpdatePayload {
  const allowsBody = typeAllowsBody(form.type);
  return {
    type: form.type,
    title: form.title.trim(),
    summary: form.summary.trim() || undefined,
    // 无正文类型（MULTIMEDIA）不携带正文与格式，避免后端能力校验拒绝
    bodyFormat: allowsBody ? form.bodyFormat || undefined : undefined,
    body: allowsBody ? form.body || undefined : undefined,
    visibility: form.visibility,
    tagIds: form.tagIds.length > 0 ? form.tagIds : undefined,
    ...(editing && form.changeNote.trim()
      ? { changeNote: form.changeNote.trim() }
      : {}),
  };
}

/** 保存前的正文校验：返回错误消息，null 表示通过。 */
export function validateContentBody(form: ContentFormState): string | null {
  if (!typeAllowsBody(form.type)) {
    return form.body.trim() || form.bodyFormat.trim()
      ? `${form.type} 类型不支持文本正文`
      : null;
  }
  const allowed = CONTENT_TYPE_BODY_FORMATS[form.type];
  if (
    form.bodyFormat &&
    !allowed.includes(form.bodyFormat as (typeof allowed)[number])
  ) {
    return `正文格式 ${form.bodyFormat} 不在允许集内`;
  }
  if (CONTENT_TYPE_BODY_REQUIRED[form.type] && !form.body.trim()) {
    return "正文不能为空";
  }
  return null;
}
