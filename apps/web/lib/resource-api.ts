// Resource API module

import type {
  Resource,
  ResourceFilter,
  ResourceListResponse,
  ResourceType,
} from "./models";
import { axiosClient } from "./client";

// Re-export types
export type { Resource, ResourceFilter, ResourceListResponse, ResourceType };

// ============ Resources API ============

export async function fetchResources(
  filter?: ResourceFilter,
): Promise<ResourceListResponse> {
  const response = await axiosClient.get<ResourceListResponse>("/resources", {
    params: filter,
  });
  return response.data;
}

export async function createResource(
  resource: Omit<Resource, "id" | "createdAt" | "updatedAt">,
): Promise<Resource> {
  const response = await axiosClient.post<Resource>("/resources", resource);
  return response.data;
}

export async function updateResource(
  id: string,
  updates: Partial<Omit<Resource, "id" | "createdAt" | "updatedAt">>,
): Promise<Resource> {
  const response = await axiosClient.patch<Resource>(`/resources/${id}`, updates);
  return response.data;
}

export async function deleteResource(id: string): Promise<void> {
  await axiosClient.delete(`/resources/${id}`);
}
