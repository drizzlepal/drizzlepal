/**
 * Skill 加载器（渐进披露 / progressive disclosure）。
 *
 * Skill = 一个目录（含 SKILL.md）或单个 Markdown 文件，带 YAML frontmatter：
 * ---
 * name: code-review
 * description: 何时使用本技能的一句话描述
 * ---
 * 正文为详细的操作指南（markdown）。
 *
 * 渐进披露策略：
 * 1. Agent 启动时只把 name + description 注入 system prompt（低 token 开销）；
 * 2. LLM 判断需要时调用 read_skill 工具加载完整正文（按需注入）。
 */
import fs from "node:fs/promises"
import path from "node:path"
import { parse as parseYaml } from "yaml"
import type { ToolDefinition } from "../core/types.js"

export interface SkillMeta {
  name: string
  description: string
  /** SKILL.md 全文正文（frontmatter 之后） */
  body: string
  /** 来源文件绝对路径 */
  source: string
}

/** 解析 SKILL.md 文本（frontmatter + 正文），返回 SkillMeta */
export function parseSkillMarkdown(text: string, source: string): SkillMeta {
  let name = ""
  let description = ""
  let body = text
  if (text.startsWith("---")) {
    const end = text.indexOf("\n---", 3)
    if (end !== -1) {
      const front = text.slice(3, end)
      body = text.slice(end + 4).replace(/^\r?\n/, "")
      try {
        const meta = parseYaml(front) as { name?: unknown; description?: unknown }
        name = typeof meta.name === "string" ? meta.name : ""
        description = typeof meta.description === "string" ? meta.description : ""
      } catch {
        // frontmatter 解析失败按无 frontmatter 处理
      }
    }
  }
  if (!name) {
    name = path.basename(source).replace(/\.(md|markdown)$/i, "")
  }
  return { name, description, body, source }
}

/** 扫描多个 skill 目录：支持 <dir>/SKILL.md 与 <dir>/*.md 两种布局 */
export async function loadSkills(dirs: string[]): Promise<SkillMeta[]> {
  const skills = new Map<string, SkillMeta>()
  for (const dir of dirs) {
    const entries = await fs
      .readdir(dir, { withFileTypes: true })
      .catch(() => null)
    if (!entries) continue
    for (const entry of entries) {
      let files: string[] = []
      if (entry.isDirectory()) {
        const skillFile = path.join(dir, entry.name, "SKILL.md")
        try {
          await fs.access(skillFile)
          files = [skillFile]
        } catch {
          // 目录内没有 SKILL.md，尝试收集其中所有 md
          const sub = await fs.readdir(path.join(dir, entry.name)).catch(() => [] as string[])
          files = sub.filter((f) => /\.md$/i.test(f)).map((f) => path.join(dir, entry.name, f))
        }
      } else if (/\.(md|markdown)$/i.test(entry.name)) {
        files = [path.join(dir, entry.name)]
      }
      for (const file of files) {
        const text = await fs.readFile(file, "utf-8").catch(() => null)
        if (text === null) continue
        const skill = parseSkillMarkdown(text, file)
        // 重名：后加载的跳过
        if (!skills.has(skill.name)) skills.set(skill.name, skill)
      }
    }
  }
  return [...skills.values()]
}

/** 生成 system prompt 中的技能清单段落 */
export function renderSkillListSection(skills: SkillMeta[]): string {
  if (skills.length === 0) return "当前没有可用技能。"
  const lines = skills.map((s) => `- ${s.name}：${s.description || "（无描述）"}`)
  return [
    "可用技能（调用 read_skill 工具获取完整指南后再执行相关任务）：",
    ...lines,
  ].join("\n")
}

/** 注册 read_skill 工具（渐进披露的按需加载入口） */
export function createSkillTools(skills: SkillMeta[]): ToolDefinition[] {
  const byName = new Map(skills.map((s) => [s.name, s]))
  const readSkill: ToolDefinition = {
    name: "read_skill",
    description: "按名称加载技能的完整操作指南（先读技能，再按指南执行任务）。",
    parameters: {
      type: "object",
      properties: {
        name: { type: "string", description: "技能名，见系统提示中的技能清单" },
      },
      required: ["name"],
    },
    async execute(args) {
      const name = String(args["name"] ?? "")
      const skill = byName.get(name)
      if (!skill) {
        return {
          content: `技能 ${name} 不存在。可用技能：${[...byName.keys()].join(", ") || "（无）"}`,
          isError: true,
        }
      }
      return { content: `技能 ${skill.name} 完整指南（来源 ${skill.source}）：\n\n${skill.body}` }
    },
  }
  return [readSkill]
}
