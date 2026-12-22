/**
 * 插件加载器（Agent 插件机制）。
 * 支持两种插件加载方式：
 * 1. 目录插件：plugins/<name>/index.ts 导出 DrizzlepalPlugin（默认导出）
 * 2. 文件插件：plugins/<name>.ts 导出 DrizzlepalPlugin（默认导出）
 *
 * 加载流程：
 * - scanPlugins(): 扫描目录，收集插件元信息（不执行代码）
 * - loadPlugins(): 动态 import 插件模块，调用 setup(ctx)，返回已初始化的插件列表
 *
 * 插件可在 setup 阶段注册工具（通过 PluginContext.registerTool），
 * 并在 hooks 阶段拦截 LLM 调用 / 工具调用。
 */
import fs from "node:fs/promises"
import path from "node:path"
import type { DrizzlepalPlugin, PluginContext, ToolDefinition } from "../core/types.js"
import type { ToolRegistry } from "../core/tools/registry.js"

export interface DiscoveredPlugin {
  name: string
  /** 插件源路径（文件或目录 index.ts） */
  entryPath: string
  /** 是否启用（读 plugins/<name>.enabled 或 env） */
  enabled: boolean
}

export class PluginLoader {
  private readonly pluginsDir: string
  private readonly registry: ToolRegistry

  constructor(pluginsDir: string, registry: ToolRegistry) {
    this.pluginsDir = pluginsDir
    this.registry = registry
  }

  /** 扫描插件目录，发现所有可用插件（不执行任何插件代码） */
  async discover(): Promise<DiscoveredPlugin[]> {
    const entries = await fs.readdir(this.pluginsDir, { withFileTypes: true }).catch(() => null)
    if (!entries) return []
    const found: DiscoveredPlugin[] = []
    for (const entry of entries) {
      const full = path.join(this.pluginsDir, entry.name)
      let entryPath = ""
      if (entry.isDirectory()) {
        // 目录插件：优先 index.ts，其次 index.js
        for (const candidate of ["index.ts", "index.js", "plugin.ts", "plugin.js"]) {
          const candidatePath = path.join(full, candidate)
          try {
            await fs.access(candidatePath)
            entryPath = candidatePath
            break
          } catch {
            // continue
          }
        }
      } else if (/^plugin\.(ts|js)$/i.test(entry.name) || /^(index|plugin)\.(ts|js)$/i.test(entry.name)) {
        entryPath = full
      }
      if (!entryPath) continue
      found.push({ name: entry.name, entryPath, enabled: true })
    }
    return found
  }

  /** 加载并初始化插件：import 模块 → setup(ctx) → 注册工具 */
  async load(plugins?: DiscoveredPlugin[]): Promise<DrizzlepalPlugin[]> {
    const discovered = plugins ?? (await this.discover())
    const loaded: DrizzlepalPlugin[] = []

    for (const dp of discovered) {
      if (!dp.enabled) continue
      try {
        const mod = await import(`file://${dp.entryPath}`)
        const plugin = mod.default ?? mod
        if (!plugin || typeof plugin.setup !== "function") {
          throw new Error(`插件 ${dp.name} 未导出符合 DrizzlepalPlugin 接口的 default 对象（缺少 setup 函数）`)
        }

        const ctx: PluginContext = {
          registerTool: (tool: ToolDefinition) => this.registry.register(tool),
          log: (level, message) => {
            console[level === "error" ? "error" : level === "warn" ? "warn" : "log"](
              `[plugin:${dp.name}] ${message}`,
            )
          },
          config: {},
        }

        await plugin.setup(ctx)
        loaded.push(plugin)
        console.log(`[plugin:${dp.name}] 已加载（v${plugin.version}）`)
      } catch (err) {
        const message = err instanceof Error ? err.message : String(err)
        console.error(`[plugin:${dp.name}] 加载失败：${message}`)
      }
    }
    return loaded
  }
}
