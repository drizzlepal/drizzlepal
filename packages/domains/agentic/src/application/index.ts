// Agentic application layer - command / query DTOs and form state. No transport.

import type { PageResult } from "@workspace/domains-common/domain";

export type { PageResult };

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

// ============ Provider form ============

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
