import { describe, expect, it } from "vitest";

import { EMPTY_CATEGORY_FORM, EMPTY_TAG_FORM } from "./index";

describe("tag application defaults", () => {
  it("provides empty tag form defaults", () => {
    expect(EMPTY_TAG_FORM).toEqual({
      name: "",
      categoryId: "",
      color: "",
      description: "",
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
