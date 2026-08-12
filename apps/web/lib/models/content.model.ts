// Content model types - match backend domains/content contract
// 个人内容域：所有 /api/contents 接口均读写当前登录用户的私有内容。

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
}

export interface ContentHighlight {
  title?: string;
  summary?: string;
  body?: string;
}

export interface Content {
  id: string;
  ownerId?: string;
  createdBy?: string;
  updatedBy?: string;
  type: ContentType;
  title: string;
  summary: string;
  bodyFormat: string;
  body: string;
  status: ContentStatus;
  visibility: ContentVisibility;
  coverObjectKey: string;
  tags?: ContentTag[];
  attachments?: ContentAttachment[];
  highlight?: ContentHighlight;
  createdAt: string;
  updatedAt: string;
}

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

export const CONTENT_STATUSES: ContentStatus[] = [
  "DRAFT",
  "PUBLISHED",
  "ARCHIVED",
];

export const CONTENT_VISIBILITIES: ContentVisibility[] = ["PRIVATE", "PUBLIC"];

export const CONTENT_BODY_FORMATS = ["MARKDOWN", "HTML", "PLAIN_TEXT"];

export const CONTENT_BODY_FORMAT_LABELS: Record<string, string> = {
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
