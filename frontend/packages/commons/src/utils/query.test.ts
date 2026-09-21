import { describe, expect, it } from "vitest";

import { toQueryString } from "./query";

describe("toQueryString", () => {
  it("returns an empty string when all values are empty", () => {
    expect(toQueryString({ a: undefined, b: null, c: "" })).toBe("");
  });

  it("serializes defined params in insertion order", () => {
    expect(
      toQueryString({ page: 1, size: 20, keyword: "hello world", status: "ACTIVE" }),
    ).toBe("?page=1&size=20&keyword=hello+world&status=ACTIVE");
  });
});
