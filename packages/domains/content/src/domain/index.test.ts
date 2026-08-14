import { describe, expect, it } from "vitest";

import { asContentType } from "./index";

describe("content domain service", () => {
  it("accepts known content types only", () => {
    expect(asContentType("NOTE")).toBe("NOTE");
    expect(asContentType("MULTIMEDIA")).toBe("MULTIMEDIA");
    expect(asContentType("UNKNOWN")).toBeUndefined();
    expect(asContentType(undefined)).toBeUndefined();
  });
});
