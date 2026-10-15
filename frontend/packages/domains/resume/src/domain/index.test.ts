import { describe, expect, it } from "vitest";

import {
  asResumeStatus,
  parseResumeProfile,
  parseTemplateLayout,
  projectPeriod,
} from "./index";

describe("resume domain service", () => {
  it("accepts known resume statuses only", () => {
    expect(asResumeStatus("DRAFT")).toBe("DRAFT");
    expect(asResumeStatus("COMPLETED")).toBe("COMPLETED");
    expect(asResumeStatus("ARCHIVED")).toBeUndefined();
    expect(asResumeStatus(undefined)).toBeUndefined();
  });

  it("parses profile json with empty fallback", () => {
    expect(parseResumeProfile('{"fullName":"张三"}')).toMatchObject({ fullName: "张三" });
    expect(parseResumeProfile("not-json").fullName).toBe("");
    expect(parseResumeProfile(null).fullName).toBe("");
  });

  it("parses template layout with default fallback", () => {
    expect(parseTemplateLayout('{"accentColor":"#ff0000"}')).toMatchObject({
      accentColor: "#ff0000",
      sections: ["profile", "skills", "projects"],
    });
    expect(parseTemplateLayout('{"sections":[]}').sections).toEqual([
      "profile",
      "skills",
      "projects",
    ]);
    expect(parseTemplateLayout(undefined).accentColor).toBe("#2563eb");
  });

  it("formats project period with ongoing support", () => {
    expect(projectPeriod({ startDate: "2023-01", endDate: "2024-06" })).toBe("2023-01 ~ 2024-06");
    expect(projectPeriod({ startDate: "2024-07", endDate: null })).toBe("2024-07 ~ 至今");
  });
});
