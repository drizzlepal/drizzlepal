import { describe, expect, it } from "vitest"
import { ToolRegistry } from "../src/core/tools/registry.js"

describe("ToolRegistry", () => {
  it("注册、列表、执行、异常兜底", async () => {
    const reg = new ToolRegistry()
    reg.register({
      name: "add",
      description: "加法",
      parameters: { type: "object", properties: { a: { type: "number" }, b: { type: "number" } }, required: ["a", "b"] },
      execute: async (args: Record<string, unknown>) => ({ content: String(Number(args["a"]) + Number(args["b"])) }),
    })
    expect(reg.list()).toHaveLength(1)
    expect(reg.get("add")?.name).toBe("add")

    const ok = await reg.execute("add", '{"a": 1, "b": 2}')
    expect(ok.content).toBe("3")
    expect(ok.isError).toBeUndefined()

    const missing = await reg.execute("nope", "{}")
    expect(missing.isError).toBe(true)
    expect(missing.content).toContain("不存在")

    const badJson = await reg.execute("add", "not json")
    expect(badJson.isError).toBe(true)

    // 执行时抛出也兜底
    reg.register({
      name: "boom",
      description: "",
      parameters: { type: "object", properties: {} },
      execute: async () => {
        throw new Error("boom")
      },
    })
    const err = await reg.execute("boom", "{}")
    expect(err.isError).toBe(true)
    expect(err.content).toContain("boom")
  })

  it("重名注册报错", () => {
    const reg = new ToolRegistry()
    reg.register({ name: "x", description: "", parameters: { type: "object", properties: {} }, execute: async () => ({ content: "1" }) })
    expect(() =>
      reg.register({ name: "x", description: "", parameters: { type: "object", properties: {} }, execute: async () => ({ content: "2" }) }),
    ).toThrow(/工具名冲突/)
  })
})
