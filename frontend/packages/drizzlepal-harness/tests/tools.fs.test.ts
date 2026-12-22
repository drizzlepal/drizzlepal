import { describe, expect, it } from "vitest"
import fs from "node:fs/promises"
import path from "node:path"
import os from "node:os"
import { createFsTools } from "../src/tools/fs.js"

async function tmpDir() {
  const d = await fs.mkdtemp(path.join(os.tmpdir(), "dp-fs-test-"))
  return d
}

describe("fs tools", () => {
  it("write -> read -> edit -> info -> move -> list -> search", async () => {
    const dir = await tmpDir()
    try {
      const fsTools = createFsTools(null)
      const read = fsTools[0]!
      const write = fsTools[1]!
      const edit = fsTools[2]!
      const list = fsTools[3]!
      const search = fsTools[4]!
      const move = fsTools[5]!
      const mkdir = fsTools[6]!
      const info = fsTools[7]!

      // write
      const file = path.join(dir, "sub", "hello.txt")
      const w = await write.execute({ path: file, content: "line one\nline two\nline three\n" })
      expect(w.isError).toBeUndefined()

      // read with offset/limit
      const r = await read.execute({ path: file, offset: 2, limit: 1 })
      expect(r.content).toContain("2 | line two")

      // edit unique
      const e = await edit.execute({ path: file, oldText: "line two", newText: "line TWO" })
      expect(e.isError).toBeUndefined()
      const r2 = await read.execute({ path: file })
      expect(r2.content).toContain("line TWO")

      // info
      const i = await info.execute({ path: file })
      expect(i.content).toContain("类型：文件")
      expect(i.content).toContain("大小：")

      // mkdir + move
      const dest = path.join(dir, "moved.txt")
      await mkdir.execute({ path: dir })
      const m = await move.execute({ from: file, to: dest })
      expect(m.isError).toBeUndefined()
      const exists = await fs.access(dest).then(() => true).catch(() => false)
      expect(exists).toBe(true)

      // list
      const l = await list.execute({ path: dir, recursive: true })
      expect(l.content).toContain("moved.txt")

      // search
      const s = await search.execute({ path: dir, pattern: "line TWO" })
      expect(s.content).toContain("moved.txt")
    } finally {
      await fs.rm(dir, { recursive: true, force: true })
    }
  })

  it("glob 过滤与二进制检测", async () => {
    const dir = await tmpDir()
    try {
      const fsTools2 = createFsTools(null)
      const read = fsTools2[0]!
      const write = fsTools2[1]!
      const list = fsTools2[3]!
      const search = fsTools2[4]!
      await write.execute({ path: path.join(dir, "a.ts"), content: "export const a = 1\n" })
      await write.execute({ path: path.join(dir, "b.md"), content: "# hello\n" })
      await write.execute({ path: path.join(dir, "bin.dat"), content: Buffer.from([0, 1, 2, 3, 0]).toString("latin1") })

      const l = await list.execute({ path: dir, glob: "*.ts" })
      expect(l.content).toContain("a.ts")
      expect(l.content).not.toContain("b.md")

      const s = await search.execute({ path: dir, pattern: "export", glob: "*.ts" })
      expect(s.content).toContain("a.ts")

      const rb = await read.execute({ path: path.join(dir, "bin.dat") })
      expect(rb.isError).toBe(true)
    } finally {
      await fs.rm(dir, { recursive: true, force: true })
    }
  })

  it("白名单根目录拦截", async () => {
    const allowed = await fs.mkdtemp(path.join(os.tmpdir(), "dp-allow-"))
    const forbidden = await fs.mkdtemp(path.join(os.tmpdir(), "dp-forbid-"))
    try {
      const read = createFsTools([allowed])[0]!
      await read.execute({ path: path.join(allowed, "x.txt") })
      // write 不在 read 上，这里只验证 read 越界
      const bad = await read.execute({ path: path.join(forbidden, "x.txt") })
      expect(bad.isError).toBe(true)
      expect(bad.content).toContain("不在允许的根目录内")
    } finally {
      await fs.rm(allowed, { recursive: true, force: true })
      await fs.rm(forbidden, { recursive: true, force: true })
    }
  })
})
