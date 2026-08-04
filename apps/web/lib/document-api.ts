import type { Document, DocumentFilter, DocumentListResponse } from "./models";
import { axiosClient } from "./client";

export type { Document, DocumentFilter, DocumentListResponse };

export async function fetchDocuments(
  filter?: DocumentFilter,
): Promise<DocumentListResponse> {
  const params: Record<string, unknown> = { ...filter };
  const response = await axiosClient.get<Document[]>("/documents", {
    params,
  });
  const data = response.data || [];
  return {
    data,
    total: data.length,
    page: filter?.page || 1,
    pageSize: filter?.pageSize || 10,
  };
}

export async function getDocumentById(id: string): Promise<Document> {
  const response = await axiosClient.get<Document>(`/documents/${id}`);
  return response.data;
}

export async function createDocument(
  document: Omit<Document, "id" | "createdAt" | "updatedAt">,
): Promise<Document> {
  const response = await axiosClient.post<Document>("/documents", document);
  return response.data;
}

export async function updateDocument(
  id: string,
  updates: Partial<Document>,
): Promise<Document> {
  const response = await axiosClient.patch<Document>(`/documents/${id}`, {
    id,
    ...updates,
  });
  return response.data;
}

export async function deleteDocument(id: string): Promise<void> {
  await axiosClient.delete(`/documents/${id}`);
}

export async function publishDocument(id: string): Promise<Document> {
  const response = await axiosClient.post<Document>(`/documents/${id}/publish`);
  return response.data;
}
