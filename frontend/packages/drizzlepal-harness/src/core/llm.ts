/**
 * OpenAI 兼容 LLM 客户端（原生 fetch，无 SDK 依赖）。
 * 适用于 OpenAI / DeepSeek / Moonshot / ollama 等所有 chat/completions 兼容端点，
 * 支持 function calling（tool calls）。
 */
import type { ChatMessage, LLMResponse, OpenAITool } from "./types.js"

export interface LLMClientOptions {
  baseURL: string
  apiKey: string
  model: string
  temperature?: number
  maxTokens?: number
  /** 请求超时（毫秒），默认 120s */
  timeoutMs?: number
  /** 自定义 fetch（测试注入用） */
  fetchImpl?: typeof fetch
}

export class LLMError extends Error {
  constructor(
    message: string,
    public readonly status?: number,
    public readonly body?: string,
  ) {
    super(message)
    this.name = "LLMError"
  }
}

export class LLMClient {
  private readonly fetchImpl: typeof fetch
  private readonly timeoutMs: number

  constructor(private readonly opts: LLMClientOptions) {
    this.fetchImpl = opts.fetchImpl ?? fetch
    this.timeoutMs = opts.timeoutMs ?? 120_000
  }

  get model(): string {
    return this.opts.model
  }

  /** 单轮对话：发送消息与工具声明，返回 assistant 响应 */
  async chat(messages: ChatMessage[], tools?: OpenAITool[]): Promise<LLMResponse> {
    const body: Record<string, unknown> = {
      model: this.opts.model,
      messages,
      temperature: this.opts.temperature ?? 0.3,
    }
    if (this.opts.maxTokens !== undefined) body.max_tokens = this.opts.maxTokens
    if (tools !== undefined && tools.length > 0) {
      body.tools = tools
      body.tool_choice = "auto"
    }

    const url = `${this.opts.baseURL.replace(/\/+$/, "")}/chat/completions`
    let res: Response
    try {
      res = await this.fetchImpl(url, {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
          ...(this.opts.apiKey ? { Authorization: `Bearer ${this.opts.apiKey}` } : {}),
        },
        body: JSON.stringify(body),
        signal: AbortSignal.timeout(this.timeoutMs),
      })
    } catch (err) {
      throw new LLMError(`LLM 请求失败：${err instanceof Error ? err.message : String(err)}`)
    }

    if (!res.ok) {
      const text = await res.text().catch(() => "")
      throw new LLMError(`LLM HTTP ${res.status}：${text.slice(0, 500)}`, res.status, text)
    }

    const json = (await res.json()) as {
      choices?: Array<{
        message?: {
          role?: string
          content?: string | null
          tool_calls?: ChatMessage["tool_calls"]
        }
        finish_reason?: string
      }>
      usage?: { prompt_tokens?: number; completion_tokens?: number; total_tokens?: number }
    }
    const choice = json.choices?.[0]
    if (!choice?.message) {
      throw new LLMError(`LLM 响应缺少 choices[0].message：${JSON.stringify(json).slice(0, 300)}`)
    }
    return {
      message: {
        role: "assistant",
        content: choice.message.content ?? null,
        tool_calls: choice.message.tool_calls ?? undefined,
      },
      finishReason: choice.finish_reason ?? "stop",
      usage: {
        promptTokens: json.usage?.prompt_tokens,
        completionTokens: json.usage?.completion_tokens,
        totalTokens: json.usage?.total_tokens,
      },
    }
  }

  /** 批量文本嵌入（OpenAI 兼容 /embeddings 端点） */
  async embed(texts: string[], model: string): Promise<number[][]> {
    const url = `${this.opts.baseURL.replace(/\/+$/, "")}/embeddings`
    const res = await this.fetchImpl(url, {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        ...(this.opts.apiKey ? { Authorization: `Bearer ${this.opts.apiKey}` } : {}),
      },
      body: JSON.stringify({ model, input: texts }),
      signal: AbortSignal.timeout(this.timeoutMs),
    })
    if (!res.ok) {
      const text = await res.text().catch(() => "")
      throw new LLMError(`Embedding HTTP ${res.status}：${text.slice(0, 300)}`, res.status, text)
    }
    const json = (await res.json()) as { data?: Array<{ embedding?: number[] }> }
    return texts.map((_, i) => {
      const vec = json.data?.[i]?.embedding
      if (!vec) throw new LLMError(`Embedding 响应缺少第 ${i} 条向量`)
      return vec
    })
  }
}
