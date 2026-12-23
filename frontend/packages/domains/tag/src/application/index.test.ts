import { describe, expect, it } from "vitest";

import {
  DEFAULT_TAG_COLOR,
  EMPTY_CATEGORY_FORM,
  EMPTY_TAG_FORM,
  isValidTagColor,
  parseAliases,
  resolveTagColor,
} from "./index";

describe("tag application defaults", () => {
  it("provides empty tag form defaults", () => {
    expect(EMPTY_TAG_FORM).toEqual({
      name: "",
      slug: "",
      categoryIds: [],
      color: "",
      description: "",
      aliases: "",
    });
  });

  it("provides empty category form defaults", () => {
    expect(EMPTY_CATEGORY_FORM).toEqual({
      name: "",
      parentId: "__root__",
      sort: "0",
      description: "",
    });
  });
});

describe("parseAliases", () => {
  it("splits on newlines and commas, trims and de-duplicates", () => {
    expect(parseAliases("  现场支持 \n 线上支持,现场支持 ,\n\n")).toEqual([
      "现场支持",
      "线上支持",
    ]);
  });

  it("returns an empty array for blank input", () => {
    expect(parseAliases("   ")).toEqual([]);
  });
});

describe("isValidTagColor", () => {
  it("accepts rgba, hex, rgb and hsl colors", () => {
    expect(isValidTagColor("rgba(59, 130, 246, 1)")).toBe(true);
    expect(isValidTagColor("#3b82f6")).toBe(true);
    expect(isValidTagColor("#3b82f6cc")).toBe(true);
    expect(isValidTagColor("rgb(1, 2, 3)")).toBe(true);
    expect(isValidTagColor("hsl(217, 91%, 60%)")).toBe(true);
  });

  it("rejects empty, malformed and fully transparent colors", () => {
    expect(isValidTagColor("")).toBe(false);
    expect(isValidTagColor("   ")).toBe(false);
    expect(isValidTagColor("blue")).toBe(false);
    expect(isValidTagColor("rgba(300, 0, 0, 1)")).toBe(false);
    expect(isValidTagColor("rgba(59, 130, 246, 0)")).toBe(false);
    expect(isValidTagColor("#12")).toBe(false);
  });
});

describe("resolveTagColor", () => {
  it("keeps valid colors and falls back to the default color when unset or invalid", () => {
    expect(resolveTagColor(" #ff0000 ")).toBe("#ff0000");
    expect(resolveTagColor("rgba(239, 68, 68, 1)")).toBe("rgba(239, 68, 68, 1)");
    expect(resolveTagColor("")).toBe(DEFAULT_TAG_COLOR);
    expect(resolveTagColor("   ")).toBe(DEFAULT_TAG_COLOR);
    expect(resolveTagColor("invalid")).toBe(DEFAULT_TAG_COLOR);
    expect(resolveTagColor("rgba(59, 130, 246, 0)")).toBe(DEFAULT_TAG_COLOR);
  });
});
