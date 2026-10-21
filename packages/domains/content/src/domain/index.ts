// Content domain - entities, enums, constants and a small domain service.
// 个人内容域：所有 /api/contents 接口均读写当前登录用户的私有内容。
// Pure domain layer: no framework, no transport, no runtime dependencies.

export type ContentType = "NOTE" | "ARTICLE" | "DOCUMENT" | "MULTIMEDIA";

export type ContentStatus = "DRAFT" | "PUBLISHED" | "ARCHIVED";

export type ContentVisibility = "PRIVATE" | "PUBLIC";

export interface ContentTag {
  id: string;
  name: string;
  categoryId: string;
  color: string;
  description?: string | null;
}

export interface ContentTagTreeNode {
  id: string;
  name: string;
  parentId: string | null;
  sort: number;
  description?: string | null;
  children: ContentTagTreeNode[];
  tags: ContentTag[];
}

export interface ContentAttachment {
  id: string;
  contentId: string;
  fileName: string;
  mimeType: string;
  sizeBytes: number;
  kind: string;
  url: string;
  createdAt: string;
  archived?: boolean;
  archivedAt?: string;
  purgeAt?: string;
  /** 关联内容标题（附件管理页展示用，可能为 null） */
  contentTitle?: string | null;
}

export interface ContentHighlight {
  title?: string;
  summary?: string;
  body?: string;
}

export interface Content {
  id: string;
  ownerId?: string;
  /** 作者展示名（后端公开口径/详情返回，登录用户名为准）。 */
  authorName?: string;
  createdBy?: string;
  updatedBy?: string;
  type: ContentType;
  title: string;
  summary: string;
  /** 正文格式；MULTIMEDIA 等无正文类型为 null。 */
  bodyFormat: string | null;
  body: string;
  status: ContentStatus;
  visibility: ContentVisibility;
  coverObjectKey: string;
  /** 阅读热度（GET 详情页自增）。 */
  heatScore?: number;
  tags?: ContentTag[];
  attachments?: ContentAttachment[];
  highlight?: ContentHighlight;
  createdAt: string;
  updatedAt: string;
}

export interface ContentRevision {
  revNo: number;
  title: string;
  summary: string;
  body: string;
  changeNote: string;
  updatedBy: string;
  createdAt: string;
}

export const CONTENT_TYPES: ContentType[] = [
  "NOTE",
  "ARTICLE",
  "DOCUMENT",
  "MULTIMEDIA",
];

export type ContentBodyFormat = "MARKDOWN" | "HTML" | "PLAIN_TEXT";

// 类型 → 正文能力矩阵（与后端 ContentType 能力对齐的单一事实来源）：
// - NOTE/ARTICLE：正文必填
// - DOCUMENT：附件为主，正文选填
// - MULTIMEDIA：纯附件容器，无文本正文（bodyFormat 恒为空）
export const CONTENT_TYPE_BODY_FORMATS: Record<
  ContentType,
  readonly ContentBodyFormat[]
> = {
  NOTE: ["MARKDOWN", "HTML", "PLAIN_TEXT"],
  ARTICLE: ["MARKDOWN", "HTML", "PLAIN_TEXT"],
  DOCUMENT: ["MARKDOWN", "HTML", "PLAIN_TEXT"],
  MULTIMEDIA: [],
};

export const CONTENT_TYPE_BODY_REQUIRED: Record<ContentType, boolean> = {
  NOTE: true,
  ARTICLE: true,
  DOCUMENT: false,
  MULTIMEDIA: false,
};

/** 该类型是否支持文本正文（允许集非空）。 */
export function typeAllowsBody(type: ContentType): boolean {
  return CONTENT_TYPE_BODY_FORMATS[type].length > 0;
}

/** 取类型默认正文格式；不支持正文的类型返回空串。 */
export function defaultBodyFormat(type: ContentType): string {
  return CONTENT_TYPE_BODY_FORMATS[type][0] ?? "";
}

export const CONTENT_STATUSES: ContentStatus[] = [
  "DRAFT",
  "PUBLISHED",
  "ARCHIVED",
];

export const CONTENT_VISIBILITIES: ContentVisibility[] = ["PRIVATE", "PUBLIC"];

export const CONTENT_BODY_FORMAT_LABELS: Record<ContentBodyFormat, string> = {
  MARKDOWN: "Markdown",
  HTML: "富文本 / HTML",
  PLAIN_TEXT: "纯文本",
};

export const CONTENT_TYPE_LABELS: Record<ContentType, string> = {
  NOTE: "笔记",
  ARTICLE: "文章",
  DOCUMENT: "文档",
  MULTIMEDIA: "多媒体",
};

export const CONTENT_STATUS_LABELS: Record<ContentStatus, string> = {
  DRAFT: "草稿",
  PUBLISHED: "已发布",
  ARCHIVED: "已归档",
};

export const CONTENT_VISIBILITY_LABELS: Record<ContentVisibility, string> = {
  PRIVATE: "私有",
  PUBLIC: "公开",
};

// ============ Content type service ============

export function asContentType(value: string | undefined): ContentType | undefined {
  return CONTENT_TYPES.includes(value as ContentType)
    ? (value as ContentType)
    : undefined;
}
