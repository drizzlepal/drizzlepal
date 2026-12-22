import { describe, expect, it } from "vitest"
import { loadEnvFile, parseEnv, getEnv, getEnvOptional } from "../src/core/env.js"

describe("env", () => {
  it("parseEnv 基础解析与引号去除", () => {
    const m = parseEnv(`# comment
KEY1=value1
KEY2="quoted value"
KEY3='single quoted'
EMPTY=
`)
    expect(m.get("KEY1")).toBe("value1")
    expect(m.get("KEY2")).toBe("quoted value")
    expect(m.get("KEY3")).toBe("single quoted")
    expect(m.get("EMPTY")).toBe("")
    expect(m.has("NOTEXIST")).toBe(false)
  })

  it("getEnvOptional 缺失返回 undefined", () => {
    loadEnvFile()
    expect(getEnvOptional("__DP_UNUSED_KEY_XYZ__")).toBeUndefined()
  })

  it("getEnv 有 fallback", () => {
    expect(getEnv("__DP_FALLBACK_TEST__", "default")).toBe("default")
  })
})
