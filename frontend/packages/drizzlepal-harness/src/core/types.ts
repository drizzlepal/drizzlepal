/**
 * 共享类型定义。
 * Agent / 工具 / 插件 / RAG 各模块的基础数据结构。
 */

/** JSON Schema 对象（宽松类型，OpenAI tool-call 与 MCP inputSchema 共用） */
export type JsonSchema = Record<string, unknown>

/** 工具调用入参 */
export type ToolArgs = Record<string, unknown>

/** 工具执行结果 */
export interface ToolResult {
  /** 返回给 LLM 的文本内容 */
  content: string
  /** 是否为错误结果（LLM 可据此重试或调整策略） */
  isError?: boolean
}

/** 工具定义：内置工具、MCP 包装工具、插件工具统一使用该接口 */
export interface ToolDefinition {
  /** 全局唯一工具名，MCP 工具自动加 `mcp__<server>__<name>` 前缀 */
  name: string
  /** 给 LLM 看的用途说明 */
  description: string
  /** JSON Schema 格式的入参定义 */
  parameters: JsonSchema
  /** 执行器 */
  execute: (args: ToolArgs) => Promise<ToolResult>
}

/** OpenAI 兼容格式的 function tool 声明 */
export interface OpenAITool {
  type: "function"
  function: {
    name: string
    description: string
    parameters: JsonSchema
  }
}

/** LLM 发起的工具调用 */
export interface ToolCall {
  id: string
  type: "function"
  function: {
    name: string
    arguments: string
  }
}

/** 对话消息（OpenAI 兼容角色） */
export interface ChatMessage {
  role: "system" | "user" | "assistant" | "tool"
  content: string | null
  /** assistant 消息携带的工具调用 */
  tool_calls?: ToolCall[]
  /** tool 消息对应的调用 id */
  tool_call_id?: string
  /** tool 消息对应的工具名 */
  name?: string
}

/** LLM 单轮响应 */
export interface LLMResponse {
  /** assistant 消息原文（含 tool_calls） */
  message: ChatMessage
  /** 结束原因：stop | tool_calls | length | ... */
  finishReason: string
  usage?: { promptTokens?: number; completionTokens?: number; totalTokens?: number }
}

/** Agent 运行时对外事件（REPL / UI 消费） */
export type AgentEvent =
  | { type: "assistant"; content: string }
  | { type: "tool_call"; name: string; args: ToolArgs }
  | { type: "tool_result"; name: string; result: ToolResult }
  | { type: "error"; message: string }

/** ===== 插件钩子 ===== */

export interface LLMCallContext {
  /** 即将发送给 LLM 的消息列表（可就地修改） */
  messages: ChatMessage[]
}

export interface ToolCallContext {
  tool: string
  args: ToolArgs
}

export interface ToolResultContext extends ToolCallContext {
  result: ToolResult
}

export interface PluginHooks {
  /** LLM 调用前触发，可修改 messages（注入上下文/审计） */
  beforeLLMCall?: (ctx: LLMCallContext) => Promise<void> | void
  /** LLM 调用后触发 */
  afterLLMCall?: (ctx: LLMCallContext & { response: LLMResponse }) => Promise<void> | void
  /** 工具执行前触发；返回对象可替换 args（参数改写/拦截） */
  beforeToolCall?: (ctx: ToolCallContext) => Promise<ToolArgs | void> | ToolArgs | void
  /** 工具执行后触发（审计/结果改写前的观测点） */
  afterToolCall?: (ctx: ToolResultContext) => Promise<void> | void
}

/** 插件上下文：setup 阶段提供给插件的能力 */
export interface PluginContext {
  /** 注册插件自带工具 */
  registerTool(tool: ToolDefinition): void
  /** 结构化日志 */
  log: (level: "info" | "warn" | "error", message: string) => void
  /** 插件私有配置（package.json 同级 plugin.config.json，可选） */
  config: Record<string, unknown>
}

/** DrizzlePal Harness 插件接口 */
export interface DrizzlepalPlugin {
  name: string
  version: string
  /** 初始化：注册工具、读取配置 */
  setup: (ctx: PluginContext) => Promise<void> | void
  /** 卸载清理（进程退出时调用） */
  teardown?: () => Promise<void> | void
  /** 生命周期钩子 */
  hooks?: PluginHooks
}
