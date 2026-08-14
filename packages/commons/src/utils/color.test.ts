import { describe, expect, it } from "vitest";

import {
  COLOR_ERROR_MESSAGES,
  isValidRgbaColor,
  validateColor,
} from "./color";

describe("color utils", () => {
  it("accepts valid rgba colors", () => {
    expect(isValidRgbaColor("rgba(255, 0, 127, 0.5)")).toBe(true);
    expect(isValidRgbaColor("rgba(0,0,0,1)")).toBe(true);
  });

  it("rejects invalid rgba colors", () => {
    expect(isValidRgbaColor("#fff")).toBe(false);
    expect(isValidRgbaColor("rgba(256, 0, 0, 1)")).toBe(false);
    expect(isValidRgbaColor("rgba(0, 0, 0, 1.5)")).toBe(false);
    expect(validateColor("not-a-color")).toBe(COLOR_ERROR_MESSAGES.INVALID_FORMAT);
    expect(validateColor("rgba(1, 2, 3, 0.2)")).toBeNull();
  });
});
