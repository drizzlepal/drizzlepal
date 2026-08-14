import { describe, expect, it } from "vitest";

import { EMPTY_FORM, toFormState, toPayload } from "./index";

describe("schedule application", () => {
  it("provides empty schedule form defaults", () => {
    expect(EMPTY_FORM).toEqual({
      title: "",
      description: "",
      startTime: undefined,
      endTime: undefined,
      allDay: false,
      location: "",
      priority: "MEDIUM",
      status: "PENDING",
      tagIds: [],
    });
  });

  it("maps schedule entity into form state", () => {
    const form = toFormState({
      id: "1",
      ownerId: "u1",
      title: "计划",
      description: "说明",
      startTime: "2024-01-02T03:04:05",
      endTime: "2024-01-02T04:05:06",
      allDay: false,
      location: "会议室",
      priority: "HIGH",
      status: "IN_PROGRESS",
      tags: [{ id: "t1", name: "标签", categoryId: "c1", color: "rgba(0,0,0,1)" }],
    });

    expect(form.title).toBe("计划");
    expect(form.startTime).toBeInstanceOf(Date);
    expect(form.endTime).toBeInstanceOf(Date);
    expect(form.tagIds).toEqual(["t1"]);
  });

  it("trims and serializes form state into payload", () => {
    const payload = toPayload({
      title: "  计划  ",
      description: " 说明 ",
      startTime: new Date(2024, 0, 2, 3, 4, 5),
      endTime: new Date(2024, 0, 2, 4, 5, 6),
      allDay: false,
      location: "  会议室  ",
      priority: "LOW",
      status: "PENDING",
      tagIds: ["t1", "t2"],
    });

    expect(payload).toEqual({
      title: "计划",
      description: "说明",
      startTime: "2024-01-02T03:04:05",
      endTime: "2024-01-02T04:05:06",
      allDay: false,
      location: "会议室",
      priority: "LOW",
      status: "PENDING",
      tagIds: ["t1", "t2"],
    });
  });
});
