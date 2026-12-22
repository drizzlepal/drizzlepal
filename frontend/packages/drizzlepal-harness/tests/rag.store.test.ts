import { describe, expect, it } from "vitest"
import fs from "node:fs/promises"
import path from "node:path"
import os from "node:os"
import { RAGStore } from "../src/rag/store.js"
import { LocalHashEmbedder } from "../src/rag/embedder.js"

describe("RAG store", () => {
  it("addSegment + search + remove + persist", async () => {
    const storePath = path.join(os.tmpdir(), `dp-rag-${Date.now()}.json`)
    try {
      const store = new RAGStore({ storePath, autoSave: true })
      const embedder = new LocalHashEmbedder(256)
      store.setEmbedder(embedder)
      await store.addSegments([
        { id: "s1", text: "DrizzlePal 是一个多语言仓库", source: "a.md" },
        { id: "s2", text: "后端使用 Java 17 与 Spring Boot", source: "b.md" },
      ])
      expect(store.size).toBe(2)

      const hits = await store.search("Java 后端", 5)
      expect(hits.length).toBeGreaterThan(0)
      expect(hits[0]!.source).toBe("b.md")
      expect(hits[0]!.score).toBeGreaterThan(0)

      await store.removeSegment("s1")
      expect(store.size).toBe(1)

      // 重新加载持久化
      const store2 = new RAGStore({ storePath, autoLoad: true, autoSave: false })
      store2.setEmbedder(embedder)
      await store2.load()
      expect(store2.size).toBe(1)
      const hits2 = await store2.search("Java", 5)
      expect(hits2.length).toBe(1)
    } finally {
      await fs.rm(storePath, { force: true })
    }
  })

  it("空库搜索返回空", async () => {
    const store = new RAGStore({ storePath: path.join(os.tmpdir(), `dp-rag-empty-${Date.now()}.json`), autoSave: false })
    const embedder = new LocalHashEmbedder(128)
    store.setEmbedder(embedder)
    await store.load()
    const hits = await store.search("whatever", 3)
    expect(hits).toEqual([])
  })
})
