/**
 * 跨平台文件系统工具集（Windows / macOS / Linux）。
 *
 * 设计要点：
 * - 全部基于 node:fs/promises + node:path，不依赖任何 shell 命令，天然跨平台；
 * - 路径统一 path.resolve 归一化（win32 下自动处理盘符与正反斜杠）；
 * - 写入采用「临时文件 + rename」原子写，避免半截文件；
 * - 文本读写统一 UTF-8，行分割兼容 LF/CRLF；
 * - 内容搜索为纯 JS 实现，glob 过滤无需安装 ripgrep；
 * - 可选 DRIZZLEPAL_FS_ROOTS 白名单限制访问范围。
 */
import { randomUUID } from "node:crypto"
import fs from "node:fs/promises"
import path from "node:path"
import process from "node:process"
import type { ToolDefinition, ToolResult } from "../core/types.js"

/** 工具函数：解析并校验路径 */
function resolvePath(p: unknown): string {
  const raw = typeof p === "string" ? p : ""
  if (!raw) throw new Error("path 参数不能为空")
  // Windows 下支持用户输入以 / 或 \ 开头的路径
  return path.resolve(raw)
}

/** 可选白名单校验：配置 DRIZZLEPAL_FS_ROOTS 后，仅允许访问白名单内路径 */
export function assertAllowed(absPath: string, roots: string[] | null): void {
  if (!roots || roots.length === 0) return
  const norm = path.resolve(absPath)
  const allowed = roots.some((root) => {
    const r = path.resolve(root)
    if (process.platform === "win32") {
      return norm.toLowerCase().startsWith(r.toLowerCase() + path.sep) || norm.toLowerCase() === r.toLowerCase()
    }
    return norm === r || norm.startsWith(r + path.sep)
  })
  if (!allowed) {
    throw new Error(`路径 ${absPath} 不在允许的根目录内（DRIZZLEPAL_FS_ROOTS：${roots.join(", ")}）`)
  }
}

/** glob 转正则：** 跨目录、* 单段、? 单字符（路径分隔符按平台处理） */
export function globToRegExp(glob: string): RegExp {
  let re = ""
  let i = 0
  while (i < glob.length) {
    const c = glob[i]
    if (c === undefined) break
    if (c === "*") {
      if (glob[i + 1] === "*") {
        re += ".*"
        i += 2
        if (glob[i] === "/" || glob[i] === "\\") i += 1 // `**/` 的斜杠并入通配
        continue
      }
      re += "[^/\\\\]*"
    } else if (c === "?") {
      re += "[^/\\\\]"
    } else if (c === "{" || c === "}") {
      re += c
    } else {
      re += c.replace(/[.+^$()|[\]\\]/g, "\\$&")
    }
    i += 1
  }
  return new RegExp(`^${re}$`)
}

/** 默认忽略的目录名 */
const IGNORED_DIRS = new Set(["node_modules", ".git", ".turbo", ".next", "dist", ".drizzlepal-harness"])

/** 二进制检测：前 8KB 内出现 \0 或不可打印字符占比过高视为二进制 */
function looksBinary(buf: Buffer): boolean {
  const sample = buf.subarray(0, 8192)
  if (sample.includes(0)) return true
  let bad = 0
  for (const b of sample) {
    if (b < 7 && b !== 0) bad += 1
    else if (b >= 0x7f && b < 0xa0) bad += 1
  }
  return sample.length > 0 && bad / sample.length > 0.1
}

/** 按行分割（兼容 CRLF） */
function splitLines(text: string): string[] {
  return text.split(/\r?\n/)
}

/** 构建文件工具集 */
export function createFsTools(roots: string[] | null): ToolDefinition[] {
  const guard = (p: string) => assertAllowed(p, roots)

  const fsRead: ToolDefinition = {
    name: "fs_read",
    description:
      "读取文本文件内容（UTF-8），带行号前缀便于定位。可指定 offset（起始行，1-based）与 limit（最多行数）。二进制文件会返回提示。",
    parameters: {
      type: "object",
      properties: {
        path: { type: "string", description: "目标文件路径（支持相对/绝对路径）" },
        offset: { type: "number", description: "起始行号（1-based），默认 1" },
        limit: { type: "number", description: "最多返回行数，默认 2000" },
      },
      required: ["path"],
    },
    async execute(args) {
      const abs = resolvePath(args["path"])
      guard(abs)
      let buf: Buffer
      try {
        buf = await fs.readFile(abs)
      } catch (err) {
        return { content: `读取失败：${err instanceof Error ? err.message : String(err)}`, isError: true }
      }
      if (looksBinary(buf)) return { content: `${abs} 是二进制文件（${buf.length} 字节），不支持文本读取`, isError: true }
      const lines = splitLines(buf.toString("utf-8"))
      const offset = Math.max(1, Number(args["offset"] ?? 1))
      const limit = Math.min(5000, Math.max(1, Number(args["limit"] ?? 2000)))
      const slice = lines.slice(offset - 1, offset - 1 + limit)
      const numbered = slice.map((line, i) => `${offset + i} | ${line}`).join("\n")
      const total = lines.length
      const shown = `${offset}..${offset - 1 + slice.length}`
      const header = `文件：${abs}（共 ${total} 行，展示 ${shown}）\n`
      return { content: header + (numbered || "（空文件）") }
    },
  }

  const fsWrite: ToolDefinition = {
    name: "fs_write",
    description:
      "原子写入文件（UTF-8）：mode=overwrite 覆盖写（默认），mode=append 追加写。自动创建父目录。先写临时文件再 rename，不会产生半截文件。",
    parameters: {
      type: "object",
      properties: {
        path: { type: "string", description: "目标文件路径" },
        content: { type: "string", description: "写入内容" },
        mode: { type: "string", enum: ["overwrite", "append"], description: "写入模式，默认 overwrite" },
      },
      required: ["path", "content"],
    },
    async execute(args) {
      const abs = resolvePath(args["path"])
      guard(abs)
      const content = String(args["content"] ?? "")
      const mode = args["mode"] === "append" ? "append" : "overwrite"
      await fs.mkdir(path.dirname(abs), { recursive: true })
      if (mode === "append") {
        await fs.appendFile(abs, content)
        return { content: `已追加 ${content.length} 字符到 ${abs}` }
      }
      const tmp = `${abs}.tmp-${process.pid}-${randomUUID().slice(0, 8)}`
      await fs.writeFile(tmp, content, "utf-8")
      await fs.rename(tmp, abs)
      return { content: `已写入 ${abs}（${content.length} 字符，覆盖写）` }
    },
  }

  const fsEdit: ToolDefinition = {
    name: "fs_edit",
    description:
      "精确替换文件中的一段文本（oldText 必须在文件中唯一匹配），适合小范围修改。不匹配或多处匹配会报错。",
    parameters: {
      type: "object",
      properties: {
        path: { type: "string", description: "目标文件路径" },
        oldText: { type: "string", description: "要替换的原文本（精确匹配）" },
        newText: { type: "string", description: "替换后的文本" },
      },
      required: ["path", "oldText", "newText"],
    },
    async execute(args) {
      const abs = resolvePath(args["path"])
      guard(abs)
      const oldText = String(args["oldText"] ?? "")
      const newText = String(args["newText"] ?? "")
      if (!oldText) return { content: "错误：oldText 不能为空", isError: true }
      const text = await fs.readFile(abs, "utf-8")
      const first = text.indexOf(oldText)
      if (first === -1) return { content: "错误：oldText 在文件中未找到", isError: true }
      if (text.indexOf(oldText, first + 1) !== -1) {
        return { content: "错误：oldText 匹配多处，请扩大上下文使其唯一", isError: true }
      }
      const updated = text.slice(0, first) + newText + text.slice(first + oldText.length)
      const tmp = `${abs}.tmp-${process.pid}-${randomUUID().slice(0, 8)}`
      await fs.writeFile(tmp, updated, "utf-8")
      await fs.rename(tmp, abs)
      return { content: `已替换 ${abs}（old ${oldText.length} 字符 → new ${newText.length} 字符）` }
    },
  }

  const fsList: ToolDefinition = {
    name: "fs_list",
    description:
      "列出目录内容。glob 可按名称过滤（如 *.ts），recursive 递归遍历（默认忽略 node_modules/.git 等）。",
    parameters: {
      type: "object",
      properties: {
        path: { type: "string", description: "目录路径，默认当前目录" },
        glob: { type: "string", description: "文件名 glob 过滤，如 *.ts、**/*.md" },
        recursive: { type: "boolean", description: "是否递归遍历子目录，默认 false" },
        maxEntries: { type: "number", description: "最多返回条目数，默认 500" },
      },
    },
    async execute(args) {
      const abs = resolvePath(args["path"] ?? ".")
      guard(abs)
      const recursive = args["recursive"] === true
      const maxEntries = Math.min(5000, Math.max(1, Number(args["maxEntries"] ?? 500)))
      const filter = typeof args["glob"] === "string" && args["glob"] ? globToRegExp(args["glob"]) : null
      const entries: string[] = []
      const total = { n: 0 }

      async function walk(dir: string, depth: number): Promise<void> {
        if (entries.length >= maxEntries || depth > 12) return
        let dirents: Array<{ name: string; isDirectory(): boolean; isFile(): boolean }>
        try {
          dirents = await fs.readdir(dir, { withFileTypes: true })
        } catch {
          return
        }
        for (const d of dirents) {
          if (entries.length >= maxEntries) return
          const full = path.join(dir, d.name)
          const rel = path.relative(abs, full)
          if (d.isDirectory()) {
            if (recursive && !IGNORED_DIRS.has(d.name)) await walk(full, depth + 1)
            if (!filter || filter.test(d.name)) {
              total.n += 1
              if (entries.length < maxEntries) entries.push(`${rel}${path.sep}`)
            }
          } else {
            if (!filter || filter.test(rel) || filter.test(d.name)) {
              total.n += 1
              if (entries.length < maxEntries) entries.push(rel)
            }
          }
        }
      }

      await walk(abs, 0)
      const body = entries.join("\n")
      return {
        content: `目录 ${abs}${total.n > entries.length ? `（共 ${total.n} 条，截断至 ${entries.length}）` : `（${entries.length} 条）`}\n${body}`,
      }
    },
  }

  const fsSearch: ToolDefinition = {
    name: "fs_search",
    description:
      "在文件内容中搜索正则或纯文本（纯 JS 实现，跨平台无需 grep/ripgrep）。glob 限定文件类型，默认忽略 node_modules 等。",
    parameters: {
      type: "object",
      properties: {
        path: { type: "string", description: "搜索根目录（或单文件）" },
        pattern: { type: "string", description: "搜索内容：JS 正则表达式" },
        glob: { type: "string", description: "文件名 glob 过滤，如 *.ts" },
        ignoreCase: { type: "boolean", description: "忽略大小写，默认 false" },
        maxResults: { type: "number", description: "最大命中数，默认 100" },
      },
      required: ["path", "pattern"],
    },
    async execute(args) {
      const abs = resolvePath(args["path"])
      guard(abs)
      const ignoreCase = args["ignoreCase"] === true
      let re: RegExp
      try {
        re = new RegExp(String(args["pattern"] ?? ""), ignoreCase ? "i" : "")
      } catch (err) {
        return { content: `正则编译失败：${err instanceof Error ? err.message : String(err)}`, isError: true }
      }
      const maxResults = Math.min(1000, Math.max(1, Number(args["maxResults"] ?? 100)))
      const filter = typeof args["glob"] === "string" && args["glob"] ? globToRegExp(args["glob"]) : null
      const hits: string[] = []
      let scanned = 0

      async function scanFile(file: string): Promise<void> {
        if (hits.length >= maxResults) return
        let buf: Buffer
        try {
          const st = await fs.stat(file)
          if (st.size > 5 * 1024 * 1024) return // 跳过超大文件
          buf = await fs.readFile(file)
        } catch {
          return
        }
        if (looksBinary(buf)) return
        scanned += 1
        const lines = splitLines(buf.toString("utf-8"))
        for (let i = 0; i < lines.length; i += 1) {
          if (hits.length >= maxResults) return
          const line = lines[i] ?? ""
          if (re.test(line)) hits.push(`${file}:${i + 1}: ${line.slice(0, 300)}`)
        }
      }

      async function walk(dir: string, depth: number): Promise<void> {
        if (hits.length >= maxResults || depth > 12) return
        let dirents: Array<{ name: string; isDirectory(): boolean; isFile(): boolean }>
        try {
          dirents = await fs.readdir(dir, { withFileTypes: true })
        } catch {
          return
        }
        for (const d of dirents) {
          if (hits.length >= maxResults) return
          const full = path.join(dir, d.name)
          if (d.isDirectory()) {
            if (!IGNORED_DIRS.has(d.name)) await walk(full, depth + 1)
          } else if (!filter || filter.test(d.name)) {
            await scanFile(full)
          }
        }
      }

      const st = await fs.stat(abs).catch(() => null)
      if (!st) return { content: `路径不存在：${abs}`, isError: true }
      if (st.isFile()) await scanFile(abs)
      else await walk(abs, 0)
      return {
        content:
          hits.length === 0
            ? `未命中（扫描 ${scanned} 个文件，pattern=${re.source}）`
            : `命中 ${hits.length} 处（扫描 ${scanned} 个文件）：\n${hits.join("\n")}`,
      }
    },
  }

  const fsMove: ToolDefinition = {
    name: "fs_move",
    description: "移动或重命名文件/目录（跨平台：同盘 rename，跨盘自动回退为 copy+delete）。",
    parameters: {
      type: "object",
      properties: {
        from: { type: "string", description: "源路径" },
        to: { type: "string", description: "目标路径" },
      },
      required: ["from", "to"],
    },
    async execute(args) {
      const from = resolvePath(args["from"])
      const to = resolvePath(args["to"])
      guard(from)
      guard(to)
      try {
        await fs.rename(from, to)
        return { content: `已移动 ${from} → ${to}` }
      } catch (err) {
        if ((err as NodeJS.ErrnoException).code !== "EXDEV") {
          return { content: `移动失败：${err instanceof Error ? err.message : String(err)}`, isError: true }
        }
        // 跨设备：copy + delete
        const st = await fs.stat(from)
        if (st.isDirectory()) {
          await fs.cp(from, to, { recursive: true })
          await fs.rm(from, { recursive: true })
        } else {
          await fs.mkdir(path.dirname(to), { recursive: true })
          await fs.copyFile(from, to)
          await fs.rm(from)
        }
        return { content: `已跨盘移动 ${from} → ${to}` }
      }
    },
  }

  const fsMkdir: ToolDefinition = {
    name: "fs_mkdir",
    description: "创建目录（recursive 默认开启，父目录不存在会一并创建）。",
    parameters: {
      type: "object",
      properties: { path: { type: "string", description: "目录路径" } },
      required: ["path"],
    },
    async execute(args) {
      const abs = resolvePath(args["path"])
      guard(abs)
      await fs.mkdir(abs, { recursive: true })
      return { content: `目录已就绪：${abs}` }
    },
  }

  const fsInfo: ToolDefinition = {
    name: "fs_info",
    description: "查看文件/目录元信息：大小、类型、权限、时间戳（ISO 格式）。",
    parameters: {
      type: "object",
      properties: { path: { type: "string", description: "目标路径" } },
      required: ["path"],
    },
    async execute(args) {
      const abs = resolvePath(args["path"])
      guard(abs)
      const st = await fs.stat(abs).catch(() => null)
      if (!st) return { content: `路径不存在：${abs}`, isError: true }
      const lines = [
        `路径：${abs}`,
        `类型：${st.isDirectory() ? "目录" : st.isFile() ? "文件" : st.isSymbolicLink() ? "符号链接" : "其他"}`,
        `大小：${st.size} 字节`,
        `权限：${(st.mode & 0o777).toString(8)}`,
        `修改时间：${st.mtime.toISOString()}`,
        `创建时间：${st.birthtime.toISOString()}`,
      ]
      return { content: lines.join("\n") }
    },
  }

  const all = [fsRead, fsWrite, fsEdit, fsList, fsSearch, fsMove, fsMkdir, fsInfo]
  return all.map((t) => ({
    ...t,
    execute: async (args: Record<string, unknown>): Promise<ToolResult> => {
      try {
        return await t.execute(args)
      } catch (err) {
        return {
          content: `工具 ${t.name} 异常：${err instanceof Error ? err.message : String(err)}`,
          isError: true,
        }
      }
    },
  }))
}
