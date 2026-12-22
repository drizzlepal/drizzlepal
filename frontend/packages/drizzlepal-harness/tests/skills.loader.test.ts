import { describe, expect, it } from "vitest"
import fs from "node:fs/promises"
import path from "node:path"
import os from "node:os"
import { loadSkills, parseSkillMarkdown, renderSkillListSection, createSkillTools } from "../src/skills/loader.js"

describe("skills loader", () => {
  it("parseSkillMarkdown frontmatter", () => {
    const s = parseSkillMarkdown(`---\nname: test-skill\ndescription: 测试描述\n---\n\n正文内容\n`, "/x/test.md")
    expect(s.name).toBe("test-skill")
    expect(s.description).toBe("测试描述")
    expect(s.body).toContain("正文内容")
    expect(s.source).toBe("/x/test.md")
  })

  it("parseSkillMarkdown 无 frontmatter 回退文件名", () => {
    const s = parseSkillMarkdown("直接正文\n", "/x/foo.md")
    expect(s.name).toBe("foo")
    expect(s.body).toBe("直接正文\n")
  })

  it("loadSkills 扫描目录与文件", async () => {
    const dir = await fs.mkdtemp(path.join(os.tmpdir(), "dp-skill-"))
    try {
      await fs.mkdir(path.join(dir, "sub"))
      await fs.writeFile(path.join(dir, "sub", "SKILL.md"), "---\nname: sub-skill\ndescription: 子目录技能\n---\n\n子正文\n")
      await fs.writeFile(path.join(dir, "single.md"), "---\nname: single-skill\ndescription: 单文件技能\n---\n\n单正文\n")

      const skills = await loadSkills([dir])
      expect(skills.map((s) => s.name).sort()).toEqual(["single-skill", "sub-skill"])
      const sub = skills.find((s) => s.name === "sub-skill")!
      expect(sub.body).toContain("子正文")

      const section = renderSkillListSection(skills)
      expect(section).toContain("sub-skill")
      expect(section).toContain("single-skill")

      // read_skill 工具
      const [tool] = createSkillTools(skills)
      expect(tool).toBeDefined()
      if (!tool) return
      const res = await tool.execute({ name: "sub-skill" })
      expect(res.content).toContain("子正文")
      const missing = await tool.execute({ name: "nope" })
      expect(missing.isError).toBe(true)
    } finally {
      await fs.rm(dir, { recursive: true, force: true })
    }
  })
})
