/**
 * 环境变量与 .env 配置加载。
 * 支持 .env 文件（KEY=VALUE，# 注释）+ 进程环境变量，进程环境优先。
 */
import { readFileSync } from "node:fs"
import path from "node:path"

let loaded = false
const fileEnv = new Map<string, string>()

/** 解析 .env 文件内容（供测试使用） */
export function parseEnv(content: string): Map<string, string> {
  const map = new Map<string, string>()
  for (const rawLine of content.split(/\r?\n/)) {
    const line = rawLine.trim()
    if (line === "" || line.startsWith("#")) continue
    const eq = line.indexOf("=")
    if (eq <= 0) continue
    const key = line.slice(0, eq).trim()
    let value = line.slice(eq + 1).trim()
    // 去除成对引号
    if (
      (value.startsWith('"') && value.endsWith('"') && value.length >= 2) ||
      (value.startsWith("'") && value.endsWith("'") && value.length >= 2)
    ) {
      value = value.slice(1, -1)
    }
    map.set(key, value)
  }
  return map
}

/** 从 cwd 开始向上查找并加载 .env（仅一次） */
export function loadEnvFile(cwd = process.cwd()): void {
  if (loaded) return
  loaded = true
  let dir = path.resolve(cwd)
  while (true) {
    const candidate = path.join(dir, ".env")
    try {
      const content = readFileSync(candidate, "utf-8")
      for (const [k, v] of parseEnv(content)) fileEnv.set(k, v)
      return
    } catch {
      const parent = path.dirname(dir)
      if (parent === dir) return
      dir = parent
    }
  }
}

/** 读取配置：进程 env > .env > 默认值 */
export function getEnv(key: string, fallback = ""): string {
  loadEnvFile()
  const proc = process.env[key]
  if (proc !== undefined && proc !== "") return proc
  return fileEnv.get(key) ?? fallback
}

/** 读取可选配置 */
export function getEnvOptional(key: string): string | undefined {
  loadEnvFile()
  const proc = process.env[key]
  if (proc !== undefined && proc !== "") return proc
  const file = fileEnv.get(key)
  return file !== undefined && file !== "" ? file : undefined
}

/** 读取布尔配置 */
export function getEnvBool(key: string, fallback = false): boolean {
  const v = getEnv(key, String(fallback))
  return v === "true" || v === "1" || v === "yes"
}

/** 读取多值配置（逗号分隔） */
export function getEnvList(key: string): string[] {
  const v = getEnvOptional(key)
  if (!v) return []
  return v
    .split(",")
    .map((s) => s.trim())
    .filter((s) => s.length > 0)
}

/** Harness 全局配置 */
export interface HarnessConfig {
  llm: { baseURL: string; apiKey: string; model: string; temperature: number; maxTokens?: number }
  embedding: { provider: "local" | "openai"; model: string }
  skillsDirs: string[]
  pluginsDir: string
  mcpConfigPath: string
  ragStorePath: string
  fsRoots: string[] | null
}

/** 汇总读取全部配置 */
export function loadHarnessConfig(cwd = process.cwd()): HarnessConfig {
  const apiKey = getEnv("DRIZZLEPAL_LLM_API_KEY")
  return {
    llm: {
      baseURL: getEnv("DRIZZLEPAL_LLM_BASE_URL", "https://api.openai.com/v1"),
      apiKey,
      model: getEnv("DRIZZLEPAL_LLM_MODEL", "gpt-4o-mini"),
      temperature: Number(getEnv("DRIZZLEPAL_LLM_TEMPERATURE", "0.3")),
      maxTokens: getEnvOptional("DRIZZLEPAL_LLM_MAX_TOKENS")
        ? Number(getEnvOptional("DRIZZLEPAL_LLM_MAX_TOKENS"))
        : undefined,
    },
    embedding: {
      provider: getEnv("DRIZZLEPAL_EMBEDDING_PROVIDER", "local") === "openai" ? "openai" : "local",
      model: getEnv("DRIZZLEPAL_EMBEDDING_MODEL", "text-embedding-3-small"),
    },
    skillsDirs: getEnvList("DRIZZLEPAL_SKILLS_DIR").length
      ? getEnvList("DRIZZLEPAL_SKILLS_DIR")
      : [path.resolve(cwd, "skills")],
    pluginsDir: getEnv("DRIZZLEPAL_PLUGINS_DIR", path.resolve(cwd, "plugins")),
    mcpConfigPath: getEnv("DRIZZLEPAL_MCP_CONFIG", path.resolve(cwd, "mcp-config.json")),
    ragStorePath: getEnv(
      "DRIZZLEPAL_RAG_STORE",
      path.resolve(cwd, ".drizzlepal-harness/rag-store.json"),
    ),
    fsRoots: getEnvList("DRIZZLEPAL_FS_ROOTS").length ? getEnvList("DRIZZLEPAL_FS_ROOTS") : null,
  }
}
