/**
 * MCP（Model Context Protocol）集成。
 * 读取 mcp-config.json，通过 stdio / SSE / StreamableHTTP 三种 transport 连接外部
 * MCP 服务器，将远端工具包装成本地 ToolDefinition（命名 mcp__<server>__<tool>），
 * 统一进入工具注册表供 LLM 调用。
 */
import { Client } from "@modelcontextprotocol/sdk/client/index.js"
import { SSEClientTransport } from "@modelcontextprotocol/sdk/client/sse.js"
import { StdioClientTransport } from "@modelcontextprotocol/sdk/client/stdio.js"
import { StreamableHTTPClientTransport } from "@modelcontextprotocol/sdk/client/streamableHttp.js"
import fs from "node:fs/promises"
import type { ToolDefinition, ToolResult } from "../core/types.js"
import type { ToolRegistry } from "../core/tools/registry.js"

/** 单个 MCP 服务器配置 */
export interface McpServerConfig {
  /** stdio 模式：可执行文件 */
  command?: string
  /** stdio 模式：命令行参数 */
  args?: string[]
  /** stdio 模式：子进程环境变量 */
  env?: Record<string, string>
  /** sse / http 模式：服务器 URL */
  url?: string
  /** 服务器配置里的 headers（http 模式） */
  headers?: Record<string, string>
  /** 显式 transport 类型；缺省时按字段推断：url 存在 → http，否则 stdio */
  type?: "stdio" | "sse" | "http"
}

/** mcp-config.json 结构（兼容 Claude Desktop 的 mcpServers 格式） */
export interface McpConfig {
  mcpServers: Record<string, McpServerConfig>
}

export interface McpConnectStatus {
  server: string
  ok: boolean
  toolCount: number
  error?: string
}

interface McpConnection {
  client: Client
  serverName: string
  toolNames: string[]
}

export class McpManager {
  private connections: McpConnection[] = []
  private registry: ToolRegistry

  constructor(registry: ToolRegistry) {
    this.registry = registry
  }

  /** 读取并连接 mcp-config.json 中声明的所有服务器（每个服务器带连接超时） */
  async loadConfig(configPath: string): Promise<McpConnectStatus[]> {
    let raw: string
    try {
      raw = await fs.readFile(configPath, "utf-8")
    } catch {
      return [] // 无配置文件视为无 MCP 服务器，静默跳过
    }
    const config = JSON.parse(raw) as McpConfig
    const servers = config.mcpServers ?? {}
    const statuses: McpConnectStatus[] = []
    for (const [name, serverCfg] of Object.entries(servers)) {
      statuses.push(await this.connectWithTimeout(name, serverCfg, 5000))
    }
    return statuses
  }

  /** 带超时的连接，避免 stdio/npx 卡死阻塞主流程 */
  private async connectWithTimeout(serverName: string, cfg: McpServerConfig, ms: number): Promise<McpConnectStatus> {
    const timeout = new Promise<McpConnectStatus>((resolve) => {
      setTimeout(() => resolve({ server: serverName, ok: false, toolCount: 0, error: `connect timeout (>${ms}ms)` }), ms)
    })
    return Promise.race([this.connect(serverName, cfg), timeout])
  }

  /** 连接单个 MCP 服务器并注册其工具 */
  async connect(serverName: string, cfg: McpServerConfig): Promise<McpConnectStatus> {
    try {
      const client = new Client({ name: "drizzlepal-harness", version: "0.1.0" }, { capabilities: {} })
      const transport = this.createTransport(cfg)
      await client.connect(transport)

      const listRes = await client.listTools()
      const toolNames: string[] = []
      for (const t of listRes.tools) {
        const wrapped = this.wrapTool(client, serverName, t)
        this.registry.replace(wrapped)
        toolNames.push(wrapped.name)
      }
      this.connections.push({ client, serverName, toolNames })
      return { server: serverName, ok: true, toolCount: toolNames.length }
    } catch (err) {
      return {
        server: serverName,
        ok: false,
        toolCount: 0,
        error: err instanceof Error ? err.message : String(err),
      }
    }
  }

  /** 按配置字段推断并创建 transport */
  private createTransport(cfg: McpServerConfig) {
    const type = cfg.type ?? (cfg.url ? "http" : "stdio")
    if (type === "stdio") {
      if (!cfg.command) throw new Error("stdio 模式缺少 command 字段")
      return new StdioClientTransport({
        command: cfg.command,
        args: cfg.args ?? [],
        env: cfg.env ? ({ ...process.env, ...cfg.env } as Record<string, string>) : undefined,
      })
    }
    if (!cfg.url) throw new Error(`${type} 模式缺少 url 字段`)
    const url = new URL(cfg.url)
    if (type === "sse") return new SSEClientTransport(url)
    return new StreamableHTTPClientTransport(url, { requestInit: { headers: cfg.headers } })
  }

  /** 将 MCP 工具包装为统一 ToolDefinition */
  private wrapTool(
    client: Client,
    serverName: string,
    tool: { name: string; description?: string; inputSchema?: Record<string, unknown> },
  ): ToolDefinition {
    const fullName = `mcp__${serverName}__${tool.name}`
    return {
      name: fullName,
      description: `[mcp:${serverName}] ${tool.description ?? ""}`.trim(),
      parameters: tool.inputSchema ?? { type: "object", properties: {} },
      async execute(args): Promise<ToolResult> {
        const res = await client.callTool({ name: tool.name, arguments: args })
        const contentArr = (res.content ?? []) as Array<{ type?: string; text?: string; uri?: string }>
        const parts = contentArr.map((c) => {
          if (typeof c.text === "string") return c.text
          if (c.uri) return `[resource] ${c.uri}`
          return `[${c.type ?? "unknown"} content]`
        })
        return { content: parts.join("\n") || `（${tool.name} 无返回内容）`, isError: Boolean(res.isError) }
      },
    }
  }

  /** 断开全部连接（进程退出时调用） */
  async shutdown(): Promise<void> {
    await Promise.allSettled(this.connections.map((c) => c.client.close()))
    this.connections = []
  }

  /** 当前连接状态摘要 */
  status(): McpConnectStatus[] {
    return this.connections.map((c) => ({
      server: c.serverName,
      ok: true,
      toolCount: c.toolNames.length,
    }))
  }
}
