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

/** 会话消息（旧版 chat 接口）。 */
export interface ChatMessage {
  id: string;
  role: "user" | "assistant" | "system";
  content: string;
  createdAt?: string;
}

/** 会话。 */
export interface Session {
  id: string;
  title: string;
  providerId: string;
  model?: string | null;
  userId: string;
  status: "ACTIVE" | "ARCHIVED" | "DELETED";
  messageCount: number;
  createdBy?: string | null;
  createdAt?: string;
  updatedBy?: string | null;
  updatedAt?: string;
}

/** 会话消息。 */
export interface SessionMessage {
  id: string;
  sessionId: string;
  role: "USER" | "ASSISTANT" | "SYSTEM";
  content: string;
  tokens?: number | null;
  metadata?: string | null;
  createdBy?: string | null;
  createdAt?: string;
}

/** 会话详情（含消息列表）。 */
export interface SessionDetail extends Session {
  messages: SessionMessage[];
}
