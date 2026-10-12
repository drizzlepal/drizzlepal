import { describe, expect, it } from "vitest";

import { EMPTY_CATEGORY_FORM, EMPTY_TAG_FORM, parseAliases } from "./index";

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
