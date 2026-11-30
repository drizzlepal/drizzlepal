import { Agent, type StreamFn } from "@earendil-works/pi-agent-core";
import { createModels, type Model } from "@earendil-works/pi-ai";
import { openrouterProvider } from "@earendil-works/pi-ai/providers/openrouter";
import { DEFAULT_BASE_URL, effectiveApiKey, readConfig, type AgentConfig } from "./config";
import { createWorkspaceTools } from "./tools";

const models = createModels();
models.setProvider(openrouterProvider());

export type AgentStreamEvent =
  | { type: "delta"; text: string }
  | { type: "tool_call"; name: string; args: unknown }
  | { type: "tool_result"; name: string; isError: boolean; text: string }
  | { type: "done" }
  | { type: "error"; message: string };

function systemPrompt(workspace: string): string {
  return [
    "你是一个独立运行的文件工作区智能体，基于 PI Agent，模型由 OpenRouter 提供。",
    `当前工作空间根目录：${workspace}`,
    "你只能访问这个工作空间内的文件。路径参数相对根目录，也可以给出根目录内的绝对路径。",
    "可用工具：list_directory（查看文件树）、read_file（读取文本）、write_file（创建或覆盖文本）。",
    "执行修改前先读取原内容；回答用中文，简短说明做了什么以及文件路径。",
  ].join("\n");
}

function resolveModel(config: AgentConfig): Model<any> {
  const known = models.getModel("openrouter", config.model);
  const fallback: Model<any> = {
    type: "chat",
    id: config.model,
    name: config.model,
    api: "openai-completions",
    provider: "openrouter",
    baseUrl: config.baseUrl || DEFAULT_BASE_URL,
    input: ["text"],
    reasoning: false,
    cost: { input: 0, output: 0, cacheRead: 0, cacheWrite: 0 },
    contextWindow: 128_000,
    maxTokens: 8_192,
  };
  const base = known ?? fallback;
  return { ...base, baseUrl: config.baseUrl || base.baseUrl };
}

const streamFn: StreamFn = (model, context, options) =>
  models.streamSimple(model, context as never, {
    ...options,
    headers: {
      "HTTP-Referer": "https://drizzlepal.space",
      "X-Title": "PI Agent Standalone",
      ...(options?.headers ?? {}),
    },
  });

function createAgent(config: AgentConfig): Agent {
  return new Agent({
    initialState: {
      systemPrompt: systemPrompt(config.workspace),
      model: resolveModel(config),
      tools: createWorkspaceTools(config.workspace),
      thinkingLevel: "off",
    },
    streamFn,
    getApiKey: () => effectiveApiKey(config),
    identity: {
      attribution: { name: "PI Agent Standalone", url: "https://drizzlepal.space" },
    },
    toolExecution: "sequential",
  });
}

let cached: { key: string; agent: Agent } | null = null;

export function getAgent(): Agent {
  const config = readConfig();
  const key = JSON.stringify([config.model, config.baseUrl, config.workspace]);
  if (!cached || cached.key !== key) cached = { key, agent: createAgent(config) };
  return cached.agent;
}

export function resetAgent(): void {
  cached = null;
}

function resultText(result: { content?: Array<{ type: string; text?: string }> }): string {
  return (result?.content ?? [])
    .filter((part) => part?.type === "text" && typeof part.text === "string")
    .map((part) => part.text as string)
    .join("\n");
}

export async function runAgentPrompt(
  message: string,
  emit: (event: AgentStreamEvent) => void,
  signal?: AbortSignal,
): Promise<void> {
  const agent = getAgent();
  if (agent.state.isStreaming) throw new Error("智能体正在处理上一条消息，请稍后再试");

  const unsubscribe = agent.subscribe((event) => {
    if (event.type === "message_update" && event.assistantMessageEvent.type === "text_delta") {
      emit({ type: "delta", text: event.assistantMessageEvent.delta });
    } else if (event.type === "tool_execution_start") {
      emit({ type: "tool_call", name: event.toolName, args: event.args });
    } else if (event.type === "tool_execution_end") {
      emit({
        type: "tool_result",
        name: event.toolName,
        isError: Boolean(event.isError),
        text: resultText(event.result),
      });
    } else if (event.type === "turn_end" && event.message.role === "assistant") {
      if (event.message.stopReason === "error") {
        emit({ type: "error", message: event.message.errorMessage || "模型请求失败" });
      } else if (event.message.stopReason === "aborted") {
        emit({ type: "error", message: "请求已中止" });
      }
    }
  });

  const onAbort = () => agent.abort();
  signal?.addEventListener("abort", onAbort);
  try {
    await agent.prompt(message);
    emit({ type: "done" });
  } catch (error) {
    emit({ type: "error", message: error instanceof Error ? error.message : String(error) });
  } finally {
    signal?.removeEventListener("abort", onAbort);
    unsubscribe();
  }
}
