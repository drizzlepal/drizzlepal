import { axiosClient } from "./client";

export type FileType = "image" | "document" | "video" | "audio" | "attachment";

export interface File {
  id: string;
  fileName: string;
  originalName: string;
  fileType: FileType;
  fileSize: number;
  mimeType: string;
  ossUrl: string;
  tagIds?: string[];
  creatorId: string;
  createdAt: Date;
  updatedAt: Date;
}

export interface FileFilter {
  fileType?: FileType;
  tagId?: string;
  page?: number;
  pageSize?: number;
}

export interface FileListResponse {
  data: File[];
  total: number;
  page: number;
  pageSize: number;
}

export interface SearchResult {
  source: File;
  highlight?: Record<string, string[]>;
}

export interface SearchResponse {
  results: SearchResult[];
  total: number;
  page: number;
  pageSize: number;
}

export async function fetchFiles(filter?: FileFilter): Promise<FileListResponse> {
  const params: Record<string, unknown> = { ...filter };
  const response = await axiosClient.get<File[]>("/files", { params });
  const data = response.data || [];
  return {
    data,
    total: data.length,
    page: filter?.page || 1,
    pageSize: filter?.pageSize || 10,
  };
}

export async function getFileById(id: string): Promise<File> {
  const response = await axiosClient.get<File>(`/files/${id}`);
  return response.data;
}

export async function uploadFile(
  file: globalThis.File,
  tagIds?: string[],
  creatorId?: string
): Promise<File> {
  const formData = new FormData();
  formData.append("file", file);
  if (tagIds) {
    formData.append("tagIds", tagIds.join(","));
  }
  if (creatorId) {
    formData.append("creatorId", creatorId);
  }

  const response = await axiosClient.post<File>("/files", formData, {
    headers: { "Content-Type": "multipart/form-data" },
  });
  return response.data;
}

export async function updateFile(
  id: string,
  updates: Partial<File>
): Promise<File> {
  const response = await axiosClient.patch<File>(`/files/${id}`, {
    id,
    ...updates,
  });
  return response.data;
}

export async function deleteFile(id: string): Promise<void> {
  await axiosClient.delete(`/files/${id}`);
}

export async function downloadFile(id: string): Promise<Blob> {
  const response = await axiosClient.get(`/files/${id}/download`, {
    responseType: "blob",
  });
  return response.data;
}

export async function searchFiles(
  keyword: string,
  page: number = 1,
  pageSize: number = 10
): Promise<SearchResponse> {
  const response = await axiosClient.get<{
    results: SearchResult[];
    total: number;
    page: number;
    pageSize: number;
  }>("/files/search", {
    params: { q: keyword, page, pageSize },
  });
  return response.data;
}

export function formatFileSize(bytes: number): string {
  if (bytes === 0) return "0 B";
  const k = 1024;
  const sizes = ["B", "KB", "MB", "GB"];
  const i = Math.floor(Math.log(bytes) / Math.log(k));
  return `${parseFloat((bytes / Math.pow(k, i)).toFixed(2))} ${sizes[i]}`;
}

export function getFileTypeLabel(type: FileType): string {
  const labels: Record<FileType, string> = {
    image: "图片",
    document: "文档",
    video: "视频",
    audio: "音频",
    attachment: "附件",
  };
  return labels[type] || type;
}

export function getFileTypeColor(type: FileType): string {
  const colors: Record<FileType, string> = {
    image: "#3b82f6",
    document: "#8b5cf6",
    video: "#ef4444",
    audio: "#f59e0b",
    attachment: "#10b981",
  };
  return colors[type] || "#6366f1";
}
