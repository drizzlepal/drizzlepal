// Agentic API - composition root: binds the transport-agnostic request
// definitions (@workspace/domains-agentic/infrastructure) to the Next.js server
// transport (serverFetch), routed through the centralized Server Action
// error middleware.

import { createServerApiClient } from "../api-client";

const api = createServerApiClient<typeof import("../../server/api/domains/agentic-api")>("agentic");

// Provider
export const fetchProviders = api.fetchProviders;
export const fetchProvider = api.fetchProvider;
export const createProvider = api.createProvider;
export const updateProvider = api.updateProvider;
export const deleteProvider = api.deleteProvider;

// Chat (legacy)
export const fetchChatMessages = api.fetchChatMessages;
export const sendChatMessage = api.sendChatMessage;

// Session
export const fetchSessions = api.fetchSessions;
export const fetchSession = api.fetchSession;
export const createSession = api.createSession;
export const updateSession = api.updateSession;
export const archiveSession = api.archiveSession;
export const restoreSession = api.restoreSession;
export const deleteSession = api.deleteSession;
export const sendMessage = api.sendMessage;
export const fetchMessages = api.fetchMessages;

export type { PageResult } from "@workspace/domains-common/domain";
export type {
  ChatMessage,
  Provider,
  Session,
  SessionDetail,
  SessionMessage,
} from "@workspace/domains-agentic/domain";
export type {
  CreateProviderPayload,
  CreateSessionPayload,
  MessageQuery,
  ProviderFormState,
  ProviderQuery,
  SendMessagePayload,
  SessionFormState,
  SessionQuery,
  UpdateProviderPayload,
  UpdateSessionPayload,
} from "@workspace/domains-agentic/application";
