// Agentic infrastructure - HTTP request definitions for provider endpoints.
// Transport-agnostic. Backend: domains/agentic controller/admin/*.

import type { ApiRequest } from "@workspace/commons/transport";
import { toQueryString } from "@workspace/commons/utils/query";
import type { PageResult } from "@workspace/domains-common/domain";
import type { ChatMessage, Provider } from "../domain";
import type {
  CreateProviderPayload,
  ProviderQuery,
  UpdateProviderPayload,
} from "../application";

function pageParams(query?: ProviderQuery) {
  return {
    page: query?.page ?? 1,
    size: query?.size ?? 10,
    ...(query?.keyword ? { keyword: query.keyword } : {}),
  };
}

export function createAgenticApi(request: ApiRequest) {
  return {
    fetchProviders: (query?: ProviderQuery) =>
      request<PageResult<Provider>>(
        `/api/agentic/providers${toQueryString(pageParams(query))}`,
      ),

    fetchProvider: (id: string) => request<Provider>(`/api/agentic/providers/${id}`),

    createProvider: (payload: CreateProviderPayload) =>
      request<Provider>("/api/agentic/providers", {
        method: "POST",
        body: JSON.stringify(payload),
      }),

    updateProvider: (id: string, payload: UpdateProviderPayload) =>
      request<Provider>(`/api/agentic/providers/${id}`, {
        method: "PUT",
        body: JSON.stringify(payload),
      }),

    deleteProvider: (id: string) =>
      request<void>(`/api/agentic/providers/${id}`, { method: "DELETE" }),

    fetchChatMessages: (providerId?: string, model?: string) =>
      request<ChatMessage[]>(
        `/api/agentic/chat/messages${toQueryString({ providerId, model })}`,
      ),

    sendChatMessage: (providerId: string, model: string, content: string) =>
      request<ChatMessage>("/api/agentic/chat/messages", {
        method: "POST",
        body: JSON.stringify({ providerId, model, content }),
      }),
  };
}
