/**
 * 工具注册表：内置工具 / MCP 包装工具 / 插件工具的统一管理。
 * 负责唯一性校验、OpenAI tools 格式转换与执行分发。
 */
import type { OpenAITool, ToolDefinition, ToolResult } from "../types.js"

export class ToolRegistry {
  private readonly tools = new Map<string, ToolDefinition>()

  /** 注册工具（重名报错，防止插件意外遮蔽内置工具） */
  register(tool: ToolDefinition): void {
    if (this.tools.has(tool.name)) {
      throw new Error(`工具名冲突：${tool.name} 已注册`)
    }
    this.tools.set(tool.name, tool)
  }

  /** 注册或替换（MCP 重连场景） */
  replace(tool: ToolDefinition): void {
    this.tools.set(tool.name, tool)
  }

  get(name: string): ToolDefinition | undefined {
    return this.tools.get(name)
  }

  list(): ToolDefinition[] {
    return [...this.tools.values()]
  }

  /** 转换为 OpenAI 兼容 tools 参数 */
  toOpenAITools(): OpenAITool[] {
    return this.list().map((t) => ({
      type: "function" as const,
      function: {
        name: t.name,
        description: t.description,
        parameters: t.parameters,
      },
    }))
  }

  /** 执行工具：负责 args 反序列化与异常兜底，永不抛出 */
  async execute(name: string, rawArgs: string | ToolResult["content"]): Promise<ToolResult> {
    const tool = this.tools.get(name)
    if (!tool) return { content: `错误：工具 ${name} 不存在`, isError: true }
    let args: Record<string, unknown>
    try {
      args = typeof rawArgs === "string" ? (JSON.parse(rawArgs || "{}") as Record<string, unknown>) : {}
    } catch {
      return { content: `错误：工具 ${name} 的 arguments 不是合法 JSON`, isError: true }
    }
    try {
      return await tool.execute(args)
    } catch (err) {
      const message = err instanceof Error ? err.message : String(err)
      return { content: `工具 ${name} 执行异常：${message}`, isError: true }
    }
  }
}
