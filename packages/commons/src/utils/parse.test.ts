import { describe, expect, it } from "vitest";

import {
  asString,
  asTagIds,
  parsePositiveInt,
  parseQueryDateTime,
} from "./parse";

describe("parse utils", () => {
  it("normalizes query string values", () => {
    expect(asString("abc")).toBe("abc");
    expect(asString(["first", "second"])).toBe("first");
    expect(asString(undefined)).toBeUndefined();
  });

  it("parses comma-separated tag ids", () => {
    expect(asTagIds("a,b, c ,,d")).toEqual(["a", "b", "c", "d"]);
    expect(asTagIds(["x, y"])).toEqual(["x", "y"]);
    expect(asTagIds(undefined)).toEqual([]);
  });

  it("parses positive integers only", () => {
    expect(parsePositiveInt("12")).toBe(12);
    expect(parsePositiveInt("0")).toBeNull();
    expect(parsePositiveInt("-1")).toBeNull();
    expect(parsePositiveInt("abc")).toBeNull();
    expect(parsePositiveInt(undefined)).toBeNull();
  });

  it("parses valid query datetimes and rejects invalid ones", () => {
    expect(parseQueryDateTime(undefined)).toBeUndefined();
    expect(parseQueryDateTime("invalid")).toBeUndefined();

    const parsed = parseQueryDateTime("2024-01-02T03:04:05");
    expect(parsed).toBeInstanceOf(Date);
    expect(parsed?.getFullYear()).toBe(2024);
  });
});
