/**
 * RAG 工具：把索引与检索暴露给 LLM。
 * - index_files：递归扫描目录、读取文本、分块、向量化、持久化；
 * - rag_search：语义检索，返回最相关片段（带来源与相似度）。
 */
import fs from "node:fs/promises"
import path from "node:path"
import type { ToolDefinition } from "../core/types.js"
import type { RAGStore } from "./store.js"

export function createRagTools(store: RAGStore): ToolDefinition[] {
  const IGNORED_DIRS = new Set(["node_modules", ".git", ".turbo", ".next", "dist", ".drizzlepal-harness"])
  const TEXT_EXT = new Set([
    ".ts", ".tsx", ".js", ".jsx", ".mjs", ".cjs",
    ".md", ".markdown", ".txt", ".json", ".yaml", ".yml", ".toml",
    ".html", ".css", ".py", ".go", ".java", ".kt", ".rb", ".rs",
    ".c", ".cpp", ".h", ".hpp", ".sh", ".bat", ".ps1",
  ])

  const indexFiles: ToolDefinition = {
    name: "index_files",
    description:
      "递归索引目录下文本文件到 RAG 知识库（分块 + 向量化 + 持久化），索引后可用 rag_search 检索。",
    parameters: {
      type: "object",
      properties: {
        path: { type: "string", description: "要索引的目录路径" },
        glob: { type: "string", description: "可选：文件名 glob 过滤，如 *.ts、**/*.md" },
        maxFiles: { type: "number", description: "最多索引文件数，默认 200" },
      },
      required: ["path"],
    },
    async execute(args) {
      const root = path.resolve(String(args["path"] ?? "."))
      const maxFiles = Math.min(1000, Math.max(1, Number(args["maxFiles"] ?? 200)))
      const filter = typeof args["glob"] === "string" && args["glob"] ? new RegExp(args["glob"]) : null
      let fileCount = 0
      let chunkCount = 0

      async function walk(dir: string, depth: number): Promise<void> {
        if (fileCount >= maxFiles || depth > 12) return
        let dirents: Array<{ name: string; isDirectory(): boolean; isFile(): boolean }>
        try {
          dirents = await fs.readdir(dir, { withFileTypes: true })
        } catch {
          return
        }
        for (const d of dirents) {
          if (fileCount >= maxFiles) return
          const full = path.join(dir, d.name)
          if (d.isDirectory()) {
            if (!IGNORED_DIRS.has(d.name)) await walk(full, depth + 1)
          } else if (TEXT_EXT.has(path.extname(d.name).toLowerCase())) {
            const rel = path.relative(root, full)
            if (filter && !filter.test(d.name) && !filter.test(rel)) continue
            fileCount += 1
            try {
              const text = await fs.readFile(full, "utf-8").catch(() => null)
              if (text === null || text.length === 0) continue
              const count = await store.indexFile(full, text)
              chunkCount += count
            } catch {
              // 单个文件失败不中断整体索引
            }
          }
        }
      }

      await walk(root, 0)
      return {
        content: `索引完成：扫描 ${fileCount} 个文件，生成 ${chunkCount} 个向量段，已持久化。`,
      }
    },
  }

  const ragSearch: ToolDefinition = {
    name: "rag_search",
    description: "在 RAG 知识库中做语义检索，返回最相关片段（带来源文件与行号）。",
    parameters: {
      type: "object",
      properties: {
        query: { type: "string", description: "检索关键词或问题" },
        topK: { type: "number", description: "返回最多条数，默认 5" },
      },
      required: ["query"],
    },
    async execute(args) {
      const query = String(args["query"] ?? "").trim()
      if (!query) return { content: "检索关键词不能为空", isError: true }
      const topK = Math.min(20, Math.max(1, Number(args["topK"] ?? 5)))
      const hits = await store.search(query, topK)
      if (hits.length === 0) return { content: "未找到相关片段（或知识库为空）。" }
      const lines = hits.map(
        (h) => `[${(h.score ?? 0).toFixed(3)}] ${h.source}:L${h.startLine}-${h.endLine}\n${h.text.slice(0, 800)}`,
      )
      return { content: `检索到 ${lines.length} 条相关片段：\n\n${lines.join("\n\n---\n\n")}` }
    },
  }

  return [indexFiles, ragSearch]
}
