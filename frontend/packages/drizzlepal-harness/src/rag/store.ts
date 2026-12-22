/**
 * RAG 知识库存储（第四步：存储 + 检索）。
 * 基于 JSON 文件持久化，无需外部向量数据库，适合中小知识库（<10k 段）。
 * 设计：
 * - 内存维护 segments（id→文本与元数据）与 embeddings（id→向量数组）；
 * 删除/覆盖按 segment id；检索采用余弦相似度对比全部向量（O(n)）；
 * 支持增量追加与持久化到本地 .json（通过 DRIZZLEPAL_RAG_STORE 配置）。
 */
import fs from "node:fs/promises"
import path from "node:path"
import type { Embedder } from "./embedder.js"

export interface Segment {
  id: string
  text: string
  source: string
  /** 原始文件路径（可选，用于索引文件溯源） */
  filePath?: string
  startLine?: number
  endLine?: number
}

export interface RAGStoreOptions {
  /** 持久化路径 */
  storePath: string
  /** 读取后自动加载，默认 true */
  autoLoad?: boolean
  /** 写入后自动持久化，默认 true */
  autoSave?: boolean
}

export class RAGStore {
  private segments = new Map<string, Segment>()
  private vectors = new Map<string, number[]>()
  private embedder: Embedder | null = null
  readonly storePath: string
  private readonly options: Required<RAGStoreOptions>

  constructor(options: RAGStoreOptions) {
    this.storePath = options.storePath
    this.options = {
      storePath: options.storePath,
      autoLoad: options.autoLoad ?? true,
      autoSave: options.autoSave ?? true,
    }
  }

  /** 注入嵌入器（首次索引前必须设置） */
  setEmbedder(embedder: Embedder): void {
    this.embedder = embedder
  }

  /** 当前段数 */
  get size(): number {
    return this.segments.size
  }

  /** 加载持久化文件（存在则覆盖内存） */
  async load(): Promise<void> {
    if (!this.options.autoLoad) return
    try {
      const raw = await fs.readFile(this.options.storePath, "utf-8")
      const json = JSON.parse(raw) as {
        segments?: Array<{ id: string; text: string; source: string; filePath?: string; startLine?: number; endLine?: number }>
        vectors?: Record<string, number[]>
      }
      this.segments.clear()
      this.vectors.clear()
      for (const s of json.segments ?? []) {
        this.segments.set(s.id, s)
      }
      for (const [id, vec] of Object.entries(json.vectors ?? {})) {
        this.vectors.set(id, vec)
      }
    } catch {
      // 首次运行无文件或文件损坏，静默新建空库
    }
  }

  /** 持久化到 JSON */
  async save(): Promise<void> {
    if (!this.options.autoSave) return
    await fs.mkdir(path.dirname(this.options.storePath), { recursive: true })
    const serializable = {
      segments: [...this.segments.values()],
      vectors: Object.fromEntries(this.vectors.entries()),
    }
    await fs.writeFile(this.options.storePath, JSON.stringify(serializable), "utf-8")
  }

  /** 批量索引文本段（自动生成向量，先删除同 id） */
  async addSegments(segments: Segment[]): Promise<void> {
    if (!this.embedder) throw new Error("RAGStore 未设置 Embedder，请先调用 setEmbedder()")
    const toIndex = segments.filter((s) => {
      const existing = this.segments.get(s.id)
      return !existing || existing.text !== s.text
    })
    if (toIndex.length === 0) return
    const texts = toIndex.map((s) => s.text)
    const vectors = await this.embedder.embed(texts)
    for (let i = 0; i < toIndex.length; i += 1) {
      const seg = toIndex[i]!
      this.segments.set(seg.id, seg)
      this.vectors.set(seg.id, vectors[i]!)
    }
    await this.save()
  }

  /** 按 id 删除段 */
  async removeSegment(id: string): Promise<void> {
    this.segments.delete(id)
    this.vectors.delete(id)
    if (this.options.autoSave) await this.save()
  }

  /** 余弦相似度（向量已在 embed 阶段 L2 归一化，此处点积即余弦） */
  private cosineSimilarity(a: number[], b: number[]): number {
    let dot = 0
    const n = Math.min(a.length, b.length)
    for (let i = 0; i < n; i += 1) dot += (a[i] ?? 0) * (b[i] ?? 0)
    return dot
  }

  /** 语义检索：返回相似度最高的 topK 段 */
  async search(query: string, topK = 5): Promise<Array<Segment & { score: number }>> {
    if (this.segments.size === 0 || !this.embedder) return []
    const embeddings = await this.embedder.embed([query])
    const qVec = embeddings[0]
    if (!qVec) return []
    const results = [...this.vectors.entries()].map(([id, vec]) => ({
      id,
      score: this.cosineSimilarity(qVec, vec!),
    }))
    results.sort((a, b) => b.score - a.score)
    const hits = results.slice(0, topK)
    return hits
      .filter((h) => h.score > 0.25) // 相似度阈值，可调
      .map((h) => {
        const seg = this.segments.get(h.id)
        if (!seg) return null
        return { ...seg, score: h.score }
      })
      .filter((x): x is Segment & { score: number } => x !== null)
  }

  /** 批量建立索引：对给定文件路径的文本内容分块 + 嵌入 */
  async indexFile(filePath: string, text: string, source?: string): Promise<number> {
    const { chunkText } = await import("./chunker.js")
    const chunks = chunkText(text, source ?? filePath)
    const segments: Segment[] = chunks.map((c) => ({
      id: `${c.source}:${c.startLine}:${c.endLine}`,
      text: c.text,
      source: source ?? filePath,
      filePath,
      startLine: c.startLine,
      endLine: c.endLine,
    }))
    await this.addSegments(segments)
    return segments.length
  }
}
