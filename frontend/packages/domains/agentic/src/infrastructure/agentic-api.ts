// Agentic infrastructure - HTTP request definitions for provider/session endpoints.
// Transport-agnostic. Backend: domains/agentic controller/admin/*.

import type { ApiRequest } from "@workspace/commons/transport";
import { toQueryString } from "@workspace/commons/utils/query";
import type { PageResult } from "@workspace/domains-common/domain";
import type { ChatMessage, Provider, Session, SessionDetail, SessionMessage } from "../domain";
import type {
  CreateProviderPayload,
  CreateSessionPayload,
  MessageQuery,
  ProviderQuery,
  SendMessagePayload,
  SessionQuery,
  UpdateProviderPayload,
  UpdateSessionPayload,
} from "../application";

function pageParams(query?: ProviderQuery) {
  return {
    page: query?.page ?? 1,
    size: query?.size ?? 10,
    ...(query?.keyword ? { keyword: query.keyword } : {}),
  };
}

function sessionParams(query?: SessionQuery) {
  return {
    page: query?.page ?? 1,
    size: query?.size ?? 20,
    ...(query?.status ? { status: query.status } : {}),
  };
}

function messageParams(query?: MessageQuery) {
  return {
    page: query?.page ?? 1,
    size: query?.size ?? 50,
  };
}

export function createAgenticApi(request: ApiRequest) {
  return {
    // ============ Provider ============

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

    // ============ Chat (legacy) ============

    fetchChatMessages: (providerId?: string, model?: string) =>
      request<ChatMessage[]>(
        `/api/agentic/chat/messages${toQueryString({ providerId, model })}`,
      ),

    sendChatMessage: (providerId: string, model: string, content: string) =>
      request<ChatMessage>("/api/agentic/chat/messages", {
        method: "POST",
        body: JSON.stringify({ providerId, model, content }),
      }),

    // ============ Session ============

    fetchSessions: (query?: SessionQuery) =>
      request<PageResult<Session>>(
        `/api/agentic/sessions${toQueryString(sessionParams(query))}`,
      ),

    fetchSession: (id: string) => request<SessionDetail>(`/api/agentic/sessions/${id}`),

    createSession: (payload: CreateSessionPayload) =>
      request<Session>("/api/agentic/sessions", {
        method: "POST",
        body: JSON.stringify(payload),
      }),

    updateSession: (id: string, payload: UpdateSessionPayload) =>
      request<Session>(`/api/agentic/sessions/${id}`, {
        method: "PUT",
        body: JSON.stringify(payload),
      }),

    archiveSession: (id: string) =>
      request<void>(`/api/agentic/sessions/${id}/archive`, { method: "PUT" }),

    restoreSession: (id: string) =>
      request<void>(`/api/agentic/sessions/${id}/restore`, { method: "PUT" }),

    deleteSession: (id: string) =>
      request<void>(`/api/agentic/sessions/${id}`, { method: "DELETE" }),

    sendMessage: (payload: SendMessagePayload) =>
      request<SessionMessage>(`/api/agentic/sessions/${payload.sessionId}/messages`, {
        method: "POST",
        body: JSON.stringify({
          providerId: payload.providerId,
          model: payload.model,
          content: payload.content,
        }),
      }),

    fetchMessages: (sessionId: string, query?: MessageQuery) =>
      request<PageResult<SessionMessage>>(
        `/api/agentic/sessions/${sessionId}/messages${toQueryString(messageParams(query))}`,
      ),
  };
}
