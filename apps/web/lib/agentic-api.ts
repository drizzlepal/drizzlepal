// Agentic API - composition root: binds the transport-agnostic request
// definitions (@workspace/domains-agentic/infrastructure) to the Next.js server
// transport (serverFetch).

"use server";

import { createAgenticApi } from "@workspace/domains-agentic/infrastructure";
import { serverFetch } from "./server/fetch";

const api = createAgenticApi(serverFetch);

export const fetchProviders = api.fetchProviders;
export const fetchProvider = api.fetchProvider;
export const createProvider = api.createProvider;
export const updateProvider = api.updateProvider;
export const deleteProvider = api.deleteProvider;
export const fetchChatMessages = api.fetchChatMessages;
export const sendChatMessage = api.sendChatMessage;

export type { PageResult } from "@workspace/domains-common/domain";
export type { ChatMessage, Provider } from "@workspace/domains-agentic/domain";
export type {
  CreateProviderPayload,
  ProviderFormState,
  ProviderQuery,
  UpdateProviderPayload,
} from "@workspace/domains-agentic/application";
