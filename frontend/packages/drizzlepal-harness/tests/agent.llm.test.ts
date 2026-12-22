import { describe, expect, it, vi, beforeEach, afterEach } from "vitest"
import { LLMClient } from "../src/core/llm.js"
import { Agent } from "../src/core/agent.js"
import { ToolRegistry } from "../src/core/tools/registry.js"

type FetchMock = ReturnType<typeof vi.fn>

function mockFetch(responses: Array<{ ok: boolean; json: unknown; status?: number }>): FetchMock {
  let i = 0
  const fn = vi.fn(async () => {
    const res = responses[Math.min(i, responses.length - 1)]!
    i += 1
    return {
      ok: res.ok,
      status: res.status ?? (res.ok ? 200 : 500),
      json: async () => res.json,
      text: async () => JSON.stringify(res.json),
    } as unknown as Response
  })
  return fn
}

describe("LLM + Agent", () => {
  let origFetch: FetchMock | undefined

  beforeEach(() => {
    origFetch = globalThis.fetch as FetchMock | undefined
  })

  afterEach(() => {
    if (origFetch) {
      vi.stubGlobal("fetch", origFetch)
    } else {
      ;(globalThis as unknown as { fetch?: unknown }).fetch = undefined
    }
    vi.restoreAllMocks()
  })

  it("LLMClient 构造与 model getter", () => {
    const c = new LLMClient({ baseURL: "http://x", apiKey: "k", model: "m" })
    expect(c.model).toBe("m")
  })

  it("Agent 无工具调用直接返回最终文本", async () => {
    const fetchMock = mockFetch([
      {
        ok: true,
        json: {
          choices: [{ message: { role: "assistant", content: "你好，我是 Agent" }, finish_reason: "stop" }],
        },
      },
    ])
    vi.stubGlobal("fetch", fetchMock)

    try {
      const llm = new LLMClient({ baseURL: "http://x", apiKey: "k", model: "m" })
      const reg = new ToolRegistry()
      const agent = new Agent({ llm, registry: reg, maxIterations: 3 })
      const result = await agent.run("你是助手", "说你好")
      expect(result.finalText).toBe("你好，我是 Agent")
      expect(result.messages[1]?.role).toBe("user")
      expect(fetchMock).toHaveBeenCalled()
    } finally {
      if (origFetch) vi.stubGlobal("fetch", origFetch)
    }
  })

  it("Agent 工具调用循环：LLM 要求调用工具后返回最终答案", async () => {
    const fetchMock = mockFetch([
      {
        ok: true,
        json: {
          choices: [{
            message: {
              role: "assistant",
              content: null,
              tool_calls: [{ id: "call_1", type: "function", function: { name: "echo", arguments: '{"text":"hi"}' } }],
            },
            finish_reason: "tool_calls",
          }],
        },
      },
      {
        ok: true,
        json: {
          choices: [{ message: { role: "assistant", content: "工具返回了：hi", finish_reason: "stop" } }],
        },
      },
    ])
    vi.stubGlobal("fetch", fetchMock)

    try {
      const llm = new LLMClient({ baseURL: "http://x", apiKey: "k", model: "m" })
      const reg = new ToolRegistry()
      reg.register({
        name: "echo",
        description: "回显文本",
        parameters: { type: "object", properties: { text: { type: "string" } }, required: ["text"] },
        execute: async (args: Record<string, unknown>) => ({ content: String(args["text"]) }),
      })
      const agent = new Agent({ llm, registry: reg, maxIterations: 5 })
      const result = await agent.run("你是助手", "调用 echo 工具")
      expect(result.finalText).toContain("hi")
      expect(result.events.some((e) => e.type === "tool_call")).toBe(true)
      expect(result.events.some((e) => e.type === "tool_result")).toBe(true)
    } finally {
      if (origFetch) vi.stubGlobal("fetch", origFetch)
    }
  })
})
