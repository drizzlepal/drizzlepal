// Agentic domain - entities. Pure domain layer: no framework, no transport.

/** 模型提供商。 */
export interface Provider {
  id: string;
  name: string;
  baseUrl: string;
  defaultModel?: string | null;
  enabled?: boolean;
  createdBy?: string | null;
  createdAt?: string;
  updatedBy?: string | null;
  updatedAt?: string;
}

/** 会话消息。 */
export interface ChatMessage {
  id: string;
  role: "user" | "assistant" | "system";
  content: string;
  createdAt?: string;
}
