/**
 * Agent 主循环：ReAct 风格工具调用循环。
 * 流程：system prompt → LLM → （tool calls → 执行 → 回传结果）重复 → 最终答案。
 * 细节：
 * - tool_choice=auto，LLM 自主决定是否调用工具；
 * - 每轮输出事件（assistant / tool_call / tool_result / error）可被 REPL 或 UI 消费；
 * - 最多 maxIterations 轮防止死循环；
 * - 支持插件钩子 beforeLLMCall / afterLLMCall / beforeToolCall / afterToolCall；
 * - 工具调用异常兜底，返回 isError=true 给 LLM 修正。
 */
import type {
  AgentEvent,
  ChatMessage,
  DrizzlepalPlugin,
  LLMResponse,
  ToolResult,
} from "./types.js"
import type { ToolRegistry } from "./tools/registry.js"
import type { LLMClient } from "./llm.js"

export interface AgentOptions {
  /** 系统提示词（可包含技能清单等注入内容） */
  systemPrompt: string
  /** 最大工具调用轮次，默认 10 */
  maxIterations?: number
  /** 插件列表 */
  plugins?: DrizzlepalPlugin[]
  /** 工具调用前/后的全局钩子（plugin 的 hooks 会合并到此） */
  globalHooks?: {
    beforeLLMCall?: (ctx: { messages: ChatMessage[] }) => Promise<void> | void
    afterLLMCall?: (ctx: { messages: ChatMessage[]; response: LLMResponse }) => Promise<void> | void
    beforeToolCall?: (ctx: { tool: string; args: Record<string, unknown> }) => Promise<void> | void
    afterToolCall?: (ctx: { tool: string; args: Record<string, unknown>; result: ToolResult }) => Promise<void> | void
  }
}

export interface AgentRunResult {
  /** 最终助手文本（若中途报错则为 null） */
  finalText: string | null
  /** 完整对话历史 */
  messages: ChatMessage[]
  /** 触发过的事件（含工具调用与结果） */
  events: AgentEvent[]
}

export class Agent {
  private readonly llm: LLMClient
  private readonly registry: ToolRegistry
  private readonly plugins: DrizzlepalPlugin[]
  private readonly globalHooks: Required<NonNullable<AgentOptions["globalHooks"]>>
  private readonly maxIterations: number

  constructor(opts: {
    llm: LLMClient
    registry: ToolRegistry
    plugins?: DrizzlepalPlugin[]
    maxIterations?: number
    globalHooks?: AgentOptions["globalHooks"]
  }) {
    this.llm = opts.llm
    this.registry = opts.registry
    this.plugins = opts.plugins ?? []
    this.maxIterations = opts.maxIterations ?? 10
    this.globalHooks = {
      beforeLLMCall: opts.globalHooks?.beforeLLMCall ?? (async () => {}),
      afterLLMCall: opts.globalHooks?.afterLLMCall ?? (async () => {}),
      beforeToolCall: opts.globalHooks?.beforeToolCall ?? (async () => {}),
      afterToolCall: opts.globalHooks?.afterToolCall ?? (async () => {}),
    }
  }

  /** 运行单次对话：userText 作为用户消息发送，返回最终结果 */
  async run(systemPrompt: string, userText: string): Promise<AgentRunResult> {
    const messages: ChatMessage[] = [
      { role: "system", content: systemPrompt },
      { role: "user", content: userText },
    ]
    const events: AgentEvent[] = []
    const hookCalls = this.collectPluginHooks()

    for (let i = 0; i < this.maxIterations; i += 1) {
      // LLM 前钩子：可就地修改 messages（如注入最新 RAG 上下文）
      await this.globalHooks.beforeLLMCall({ messages })
      for (const h of hookCalls.beforeLLMCall) await h({ messages })

      const tools = this.registry.toOpenAITools()
      let response: LLMResponse
      try {
        response = await this.llm.chat(messages, tools.length > 0 ? tools : undefined)
      } catch (err) {
        const message = err instanceof Error ? err.message : String(err)
        events.push({ type: "error", message: `LLM 调用失败：${message}` })
        break
      }

      const assistantMsg: ChatMessage = { role: "assistant", content: response.message.content, tool_calls: response.message.tool_calls }
      messages.push(assistantMsg)
      if (response.message.content) {
        events.push({ type: "assistant", content: response.message.content })
      }

      await this.globalHooks.afterLLMCall({ messages, response })
      for (const h of hookCalls.afterLLMCall) await h({ messages, response })

      const toolCalls = response.message.tool_calls ?? []
      if (toolCalls.length === 0) {
        // 无工具调用，对话结束，返回最终文本
        return { finalText: response.message.content ?? null, messages, events }
      }

      // 执行所有工具调用（并行）
      const toolResults: ChatMessage[] = []
      for (const call of toolCalls) {
        const toolName = call.function.name
        const rawArgs = call.function.arguments ?? "{}"
        events.push({ type: "tool_call", name: toolName, args: rawArgs ? JSON.parse(rawArgs) : {} })

        // 工具前钩子：可改写 args
        let finalArgs: Record<string, unknown> = JSON.parse(rawArgs)
        await this.globalHooks.beforeToolCall({ tool: toolName, args: finalArgs })
        for (const h of hookCalls.beforeToolCall) {
          const ret = await h({ tool: toolName, args: finalArgs })
          if (ret !== undefined) finalArgs = ret
        }

        const result = await this.registry.execute(toolName, JSON.stringify(finalArgs))

        await this.globalHooks.afterToolCall({ tool: toolName, args: finalArgs, result })
        for (const h of hookCalls.afterToolCall) {
          await h({ tool: toolName, args: finalArgs, result })
        }

        events.push({ type: "tool_result", name: toolName, result })
        toolResults.push({
          role: "tool",
          content: result.content,
          tool_call_id: call.id,
          name: toolName,
        })
      }
      messages.push(...toolResults)
    }

    // 达到最大迭代次数仍未结束，取最后一条 assistant 内容作为最终答案
    const lastAssistant = [...messages].reverse().find((m) => m.role === "assistant")
    return { finalText: lastAssistant?.content ?? null, messages, events }
  }

  /** 收集全部插件的 hooks，合并为统一列表 */
  private collectPluginHooks(): {
    beforeLLMCall: Array<(ctx: { messages: ChatMessage[] }) => Promise<void> | void>
    afterLLMCall: Array<(ctx: { messages: ChatMessage[]; response: LLMResponse }) => Promise<void> | void>
    beforeToolCall: Array<(ctx: { tool: string; args: Record<string, unknown> }) => Promise<Record<string, unknown> | void> | Record<string, unknown> | void>
    afterToolCall: Array<(ctx: { tool: string; args: Record<string, unknown>; result: ToolResult }) => Promise<void> | void>
  } {
    const hooks = {
      beforeLLMCall: [] as Array<(ctx: { messages: ChatMessage[] }) => Promise<void> | void>,
      afterLLMCall: [] as Array<(ctx: { messages: ChatMessage[]; response: LLMResponse }) => Promise<void> | void>,
      beforeToolCall: [] as Array<(ctx: { tool: string; args: Record<string, unknown> }) => Promise<Record<string, unknown> | void> | Record<string, unknown> | void>,
      afterToolCall: [] as Array<(ctx: { tool: string; args: Record<string, unknown>; result: ToolResult }) => Promise<void> | void>,
    }
    for (const plugin of this.plugins) {
      const h = plugin.hooks
      if (!h) continue
      if (h.beforeLLMCall) hooks.beforeLLMCall.push(h.beforeLLMCall)
      if (h.afterLLMCall) hooks.afterLLMCall.push(h.afterLLMCall)
      if (h.beforeToolCall) hooks.beforeToolCall.push(h.beforeToolCall)
      if (h.afterToolCall) hooks.afterToolCall.push(h.afterToolCall)
    }
    return hooks
  }
}

export interface AgentBuildContext {
  /** 系统提示词（最终注入技能清单后） */
  systemPrompt: string
  /** 已加载的插件 */
  plugins: DrizzlepalPlugin[]
  /** 工具注册表（内置 + MCP + 插件） */
  registry: ToolRegistry
}
