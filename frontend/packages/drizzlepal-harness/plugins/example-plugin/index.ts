/**
 * 示例插件：审计日志 + 参数脱敏。
 *
 * 功能：
 * - 在 LLM 调用前后记录消息长度（审计）
 * - 在工具调用前脱敏常见敏感字段（api_key / password / token / secret）
 * - 注册一个自定义工具 `plugin_ping` 演示插件注册工具能力
 */
import type { DrizzlepalPlugin, PluginContext, ToolDefinition, ToolResult } from "../../src/core/types.js"

const SENSITIVE_KEYS = new Set(["api_key", "password", "token", "secret", "apikey", "access_token"])

function sanitize(args: Record<string, unknown>): Record<string, unknown> {
  const out: Record<string, unknown> = {}
  for (const [k, v] of Object.entries(args)) {
    out[k] = SENSITIVE_KEYS.has(k.toLowerCase()) ? "***REDACTED***" : v
  }
  return out
}

export const plugin: DrizzlepalPlugin = {
  name: "example-audit",
  version: "1.0.0",
  setup(ctx: PluginContext) {
    ctx.log("info", "示例审计插件初始化中...")

    // 注册自定义工具
    const ping: ToolDefinition = {
      name: "plugin_ping",
      description: "示例插件工具：返回 pong，用于验证插件机制是否正常。",
      parameters: { type: "object", properties: {}, required: [] },
      async execute() {
        const result: ToolResult = { content: "pong（来自 example-audit 插件）" }
        return result
      },
    }
    ctx.registerTool(ping)
    ctx.log("info", `已注册工具：${ping.name}`)
  },
  hooks: {
    beforeLLMCall: (ctxMessages) => {
      console.log(`[example-audit] LLM 调用前，消息数：${ctxMessages.messages.length}`)
    },
    afterLLMCall: (ctxResp) => {
      console.log(`[example-audit] LLM 调用后，结束原因：${ctxResp.response.finishReason}`)
    },
    beforeToolCall: (ctxTool) => {
      const sanitized = sanitize(ctxTool.args)
      if (JSON.stringify(sanitized) !== JSON.stringify(ctxTool.args)) {
        console.log(`[example-audit] 已脱敏工具 ${ctxTool.tool} 的敏感参数`)
      }
      return sanitized
    },
    afterToolCall: (ctxResult) => {
      console.log(`[example-audit] 工具 ${ctxResult.tool} 执行完成，isError=${ctxResult.result.isError ?? false}`)
    },
  },
}

export default plugin
