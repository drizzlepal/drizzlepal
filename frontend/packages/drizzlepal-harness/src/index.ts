#!/usr/bin/env node
/**
 * DrizzlePal Harness — CLI 入口。
 * 命令：
 *   chat              交互式对话（默认命令）
 *   index-files <path> 索引本地文件到 RAG 知识库
 *   rag-search <query> 检索 RAG 知识库
 *   mcp-status        查看 MCP 服务器连接状态
 *   skills            列出已加载的技能
 *   --help            显示帮助
 *
 * 环境变量：见 .env.example
 */
import { Command } from "commander"
import readline from "node:readline/promises"
import fs from "node:fs/promises"
import path from "node:path"
import process from "node:process"
import { loadHarnessConfig } from "./core/env.js"
import { LLMClient } from "./core/llm.js"
import { ToolRegistry } from "./core/tools/registry.js"
import { createFsTools } from "./tools/fs.js"
import { McpManager } from "./tools/mcp.js"
import { loadSkills, renderSkillListSection, createSkillTools } from "./skills/loader.js"
import { createEmbedder } from "./rag/embedder.js"
import { RAGStore } from "./rag/store.js"
import { createRagTools } from "./rag/tools.js"
import { Agent } from "./core/agent.js"
import { PluginLoader } from "./plugins/loader.js"

interface HarnessCtx {
  agent: Agent
  registry: ToolRegistry
  skills: Awaited<ReturnType<typeof loadSkills>>
  mcpManager: McpManager
  ragStore: RAGStore
  llm: LLMClient
}

async function buildHarness(config = loadHarnessConfig()): Promise<HarnessCtx> {
  const registry = new ToolRegistry()

  // 1. 内置文件工具
  for (const tool of createFsTools(config.fsRoots)) registry.register(tool)

  // 2. MCP 集成（连接外部服务器，将远端工具注册为 mcp__<server>__<tool>）
  const mcpManager = new McpManager(registry)
  const mcpStatus = await mcpManager.loadConfig(config.mcpConfigPath)
  for (const s of mcpStatus) {
    if (s.ok) process.stderr.write(`[mcp:${s.server}] 已连接，${s.toolCount} 个工具\n`)
    else process.stderr.write(`[mcp:${s.server}] 连接失败：${s.error}\n`)
  }

  // 3. RAG 知识库（本地持久化，嵌入器按配置切换）
  const llm = new LLMClient({
    baseURL: config.llm.baseURL,
    apiKey: config.llm.apiKey,
    model: config.llm.model,
    temperature: config.llm.temperature,
    maxTokens: config.llm.maxTokens,
  })
  const embedder = createEmbedder(config.embedding.provider, llm, config.embedding.model)
  const ragStore = new RAGStore({ storePath: config.ragStorePath })
  await ragStore.load()
  ragStore.setEmbedder(embedder)
  for (const tool of createRagTools(ragStore)) registry.register(tool)

  // 4. Skill 加载（渐进披露：只把 name+description 注入 system prompt）
  const skills = await loadSkills(config.skillsDirs)
  for (const tool of createSkillTools(skills)) registry.register(tool)

  // 5. 插件机制
  const pluginLoader = new PluginLoader(config.pluginsDir, registry)
  const plugins = await pluginLoader.load()

  // 6. Agent 主循环
  const agent = new Agent({
    llm,
    registry,
    plugins,
    maxIterations: 12,
    globalHooks: {
      beforeLLMCall: () => {
        // 扩展点：可在此自动注入最新 RAG 上下文、审计日志等
      },
    },
  })

  return { agent, registry, skills, mcpManager, ragStore, llm }
}

async function chatCommand() {
  const ctx = await buildHarness()
  const skillSection = renderSkillListSection(ctx.skills)
  const toolList = ctx.registry.list().map((t) => `- ${t.name}：${t.description}`).join("\n")
  const systemPrompt = `你是 DrizzlePal Agent，一个能够跨平台读写文件、调用 MCP 服务器、检索本地知识库、加载技能与插件的智能助手。

可用工具：
${toolList}

${skillSection}

原则：
1. 先理解用户意图，必要时调用工具获取信息后再作答；
2. 文件读写优先使用 fs_* 工具，不要尝试 shell 命令；
3. 需要调用外部服务能力时，优先检查 mcp__* 工具；
4. 涉及技能时，先 read_skill 获取完整指南，再按指南执行；
5. 所有回答使用中文，简洁明了。
`

  const rl = readline.createInterface({ input: process.stdin, output: process.stdout, terminal: true })
  try {
    while (true) {
      const userInput = await rl.question("\n你：")
      if (!userInput || /^(exit|quit|:q|退出)$/i.test(userInput.trim())) break
      const result = await ctx.agent.run(systemPrompt, userInput)
      if (result.finalText) process.stdout.write(`\nAgent：${result.finalText}\n`)
      else process.stdout.write("\nAgent：（未生成最终答案，已达最大迭代次数或中途出错）\n")
    }
  } finally {
    rl.close()
    await ctx.mcpManager.shutdown?.()
  }
}

const INDEX_IGNORED_DIRS = new Set(["node_modules", ".git", ".turbo", ".next", "dist", ".drizzlepal-harness"])
const INDEX_TEXT_EXT = new Set([
  ".ts", ".tsx", ".js", ".jsx", ".mjs", ".cjs",
  ".md", ".markdown", ".txt", ".json", ".yaml", ".yml", ".toml",
  ".html", ".css", ".py", ".go", ".java", ".kt", ".rb", ".rs",
  ".c", ".cpp", ".h", ".hpp", ".sh", ".bat", ".ps1",
])

async function indexFilesCommand(pathArg: string) {
  const ctx = await buildHarness()
  const root = path.resolve(pathArg)
  const st = await fs.stat(root).catch(() => null)
  if (!st) { process.stderr.write(`路径不存在：${pathArg}\n`); process.exit(1) }
  let fileCount = 0
  let chunkCount = 0

  async function walk(dir: string): Promise<void> {
    const ents = await fs.readdir(dir, { withFileTypes: true }).catch(() => null)
    if (!ents) return
    for (const d of ents) {
      const full = path.join(dir, d.name)
      if (d.isDirectory()) {
        if (!INDEX_IGNORED_DIRS.has(d.name)) await walk(full)
      } else if (INDEX_TEXT_EXT.has(path.extname(d.name).toLowerCase())) {
        const text = await fs.readFile(full, "utf-8").catch(() => null)
        if (text) {
          fileCount += 1
          chunkCount += await ctx.ragStore.indexFile(full, text)
        }
      }
    }
  }

  if (st.isFile()) {
    const text = await fs.readFile(root, "utf-8")
    fileCount = 1
    chunkCount = await ctx.ragStore.indexFile(root, text)
  } else {
    await walk(root)
  }
  process.stdout.write(`索引完成：${fileCount} 个文件，${chunkCount} 个向量段，已持久化到 ${ctx.ragStore.storePath}\n`)
}

async function ragSearchCommand(query: string) {
  const ctx = await buildHarness()
  const hits = await ctx.ragStore.search(query, 5)
  if (hits.length === 0) { process.stdout.write("未找到相关片段（或知识库为空）。\n"); return }
  for (const h of hits) {
    process.stdout.write(`[${(h.score ?? 0).toFixed(3)}] ${h.source}:L${h.startLine}-${h.endLine}\n${h.text.slice(0, 600)}\n---\n`)
  }
}

async function mcpStatusCommand() {
  await buildHarness() // 状态已在构建时打印到 stderr
}

async function skillsCommand() {
  const ctx = await buildHarness()
  process.stdout.write(renderSkillListSection(ctx.skills) + "\n")
}

const program = new Command()
program.name("drizzlepal-harness").description("跨平台 TS Agent harness").version("0.1.0")
program.command("chat").description("交互式对话").action(chatCommand)
program.command("index-files <path>").description("索引文件到 RAG 知识库").action(indexFilesCommand)
program.command("rag-search <query>").description("RAG 语义检索").action(ragSearchCommand)
program.command("mcp-status").description("查看 MCP 服务器连接状态").action(mcpStatusCommand)
program.command("skills").description("列出已加载技能").action(skillsCommand)

const rawArgs = process.argv.slice(2)
const subCommands = new Set(["chat", "index-files", "rag-search", "mcp-status", "skills"])
if (rawArgs.length === 0 || !subCommands.has(rawArgs[0]!)) {
  void chatCommand()
} else {
  void program.parseAsync(process.argv).catch((err) => {
    process.stderr.write(`${err.message}\n`)
    process.exit(1)
  })
}
