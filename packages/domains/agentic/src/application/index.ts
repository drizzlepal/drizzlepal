// Agentic application layer - command / query DTOs and form state. No transport.

import type { PageResult } from "@workspace/domains-common/domain";

export type { PageResult };

// ============ Provider ============

export interface CreateProviderPayload {
  name: string;
  baseUrl: string;
  apiKey: string;
  defaultModel?: string | null;
}

export interface UpdateProviderPayload {
  name: string;
  baseUrl: string;
  apiKey?: string;
  defaultModel?: string | null;
  enabled?: boolean;
}

export interface ProviderQuery {
  page?: number;
  size?: number;
  keyword?: string;
}

export interface ProviderFormState {
  name: string;
  baseUrl: string;
  apiKey: string;
  defaultModel: string;
}

export const EMPTY_PROVIDER_FORM: ProviderFormState = {
  name: "",
  baseUrl: "",
  apiKey: "",
  defaultModel: "",
};

// ============ Session ============

export interface CreateSessionPayload {
  title: string;
  providerId: string;
  model?: string | null;
}

export interface UpdateSessionPayload {
  title?: string;
  model?: string | null;
}

export interface SendMessagePayload {
  sessionId: string;
  providerId?: string;
  model?: string;
  content: string;
}

export interface SessionQuery {
  page?: number;
  size?: number;
  status?: string;
}

export interface MessageQuery {
  page?: number;
  size?: number;
}

export interface SessionFormState {
  title: string;
  providerId: string;
  model: string;
}

export const EMPTY_SESSION_FORM: SessionFormState = {
  title: "",
  providerId: "",
  model: "",
};
