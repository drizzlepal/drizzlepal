import { describe, expect, it } from "vitest";

import {
  endOfDay,
  formatDate,
  formatDateTime,
  parseDateTime,
  parseScheduleDateTime,
  startOfDay,
  toBackendDateTime,
} from "./date";

describe("date utils", () => {
  it("formats date and time in local calendar fields", () => {
    const date = new Date(2024, 0, 2, 3, 4, 5);

    expect(formatDate(date)).toBe("2024-01-02");
    expect(formatDateTime(date)).toBe("2024-01-02 03:04");
    expect(toBackendDateTime(date)).toBe("2024-01-02T03:04:05");
  });

  it("creates start and end of day copies", () => {
    const date = new Date(2024, 5, 8, 9, 10, 11, 512);

    const start = startOfDay(date);
    const end = endOfDay(date);

    expect(start).not.toBe(date);
    expect(end).not.toBe(date);
    expect(start.getHours()).toBe(0);
    expect(start.getMinutes()).toBe(0);
    expect(start.getSeconds()).toBe(0);
    expect(start.getMilliseconds()).toBe(0);
    expect(end.getHours()).toBe(23);
    expect(end.getMinutes()).toBe(59);
    expect(end.getSeconds()).toBe(59);
    expect(end.getMilliseconds()).toBe(999);
  });

  it("parses ISO-like strings for both generic and schedule helpers", () => {
    const value = "2024-01-02T03:04:05";

    const parsed = parseDateTime(value);
    const scheduleParsed = parseScheduleDateTime(value);

    expect(parsed.getFullYear()).toBe(2024);
    expect(parsed.getMonth()).toBe(0);
    expect(parsed.getDate()).toBe(2);
    expect(scheduleParsed.getTime()).toBe(parsed.getTime());
  });
});
