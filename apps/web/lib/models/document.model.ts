// Document model for Content Management

export type DocumentType = "markdown" | "ppt" | "office";
export type DocumentStatus = "draft" | "published" | "archived";

export interface Document {
  id: string;
  title: string;
  type: DocumentType;
  status: DocumentStatus;
  content?: string;
  fileUrl?: string;
  previewUrl?: string;
  creatorId: string;
  tagIds?: string[];
  createdAt: Date;
  updatedAt: Date;
}

export interface DocumentFilter {
  keyword?: string;
  type?: DocumentType;
  status?: DocumentStatus;
  page?: number;
  pageSize?: number;
}

export interface DocumentListResponse {
  data: Document[];
  total: number;
  page: number;
  pageSize: number;
}
