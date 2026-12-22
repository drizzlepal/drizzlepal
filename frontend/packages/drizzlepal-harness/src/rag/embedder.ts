/**
 * 嵌入器（RAG 第二步）。
 * 两种实现：
 * - LocalHashEmbedder：纯本地词包 + FNV-1a 哈希投影，离线可用、零成本；
 * - OpenAIEmbedder：调用 OpenAI 兼容 /embeddings 端点，质量更好。
 * 由 DRIZZLEPAL_EMBEDDING_PROVIDER 切换。
 */
import type { LLMClient } from "../core/llm.js"

export interface Embedder {
  readonly name: string
  readonly dim: number
  embed(texts: string[]): Promise<number[][]>
}

/** FNV-1a 32 位哈希 */
function fnv1a(str: string): number {
  let h = 0x811c9dc5
  for (let i = 0; i < str.length; i += 1) {
    h ^= str.charCodeAt(i)
    h = Math.imul(h, 0x01000193) >>> 0
  }
  return h >>> 0
}

/** Unicode 分词：提取字母/数字连续段（中英混合可分） */
function tokenize(text: string): string[] {
  return text
    .toLowerCase()
    .match(/[\p{L}\p{N}]+/gu)
    ?.map((t) => (t.length > 3 ? t.slice(0, 32) : t)) ?? []
}

/** 本地哈希嵌入器：词 → 哈希桶 → L2 归一化向量（离线、确定性） */
export class LocalHashEmbedder implements Embedder {
  readonly name = "local-hash"
  readonly dim: number

  constructor(dim = 512) {
    this.dim = dim
  }

  async embed(texts: string[]): Promise<number[][]> {
    return texts.map((t) => this.embedOne(t))
  }

  private embedOne(text: string): number[] {
    const vec = new Array<number>(this.dim).fill(0)
    const tokens = tokenize(text)
    for (const tok of tokens) {
      const h = fnv1a(tok)
      const idx = h % this.dim
      const sign = (h & 0x8000) === 0 ? 1 : -1 // 用低位符号打散正负，增加区分度
      vec[idx] = (vec[idx] ?? 0) + sign
      // 二元组（bigram）增强语序信息
      const h2 = fnv1a(`bi:${tok}`)
      const idx2 = h2 % this.dim
      vec[idx2] = (vec[idx2] ?? 0) + 1
    }
    // L2 归一化（余弦相似度只关心方向）
    let norm = 0
    for (const v of vec) norm += v * v
    if (norm > 0) {
      const s = Math.sqrt(norm)
      for (let i = 0; i < vec.length; i += 1) vec[i] = (vec[i] ?? 0) / s
    }
    return vec
  }
}

/** OpenAI 兼容嵌入器（支持 text-embedding-3-small 等） */
export class OpenAIEmbedder implements Embedder {
  readonly name = "openai"
  readonly dim: number

  constructor(
    private readonly llm: LLMClient,
    private readonly model: string,
    dim = 1536,
  ) {
    this.dim = dim
  }

  async embed(texts: string[]): Promise<number[][]> {
    return this.llm.embed(texts, this.model)
  }
}

/** 按配置创建嵌入器 */
export function createEmbedder(provider: "local" | "openai", llm: LLMClient, model: string): Embedder {
  if (provider === "openai") return new OpenAIEmbedder(llm, model)
  return new LocalHashEmbedder()
}
