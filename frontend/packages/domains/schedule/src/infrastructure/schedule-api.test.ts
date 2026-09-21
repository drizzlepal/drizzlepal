import { describe, expect, it, vi } from "vitest";

import type { ApiRequest } from "@workspace/commons/transport";

import { createScheduleApi } from "./schedule-api";

describe("createScheduleApi", () => {
  it("builds admin schedule queries with joined tag ids", async () => {
    const request = vi.fn(async () => ({ records: [], total: 0, page: 1, size: 20 }));
    const api = createScheduleApi(request as ApiRequest);

    await api.fetchSchedulePage({
      keyword: "alpha",
      ownerId: "u1",
      startTime: "2024-01-01T00:00:00",
      endTime: "2024-01-31T23:59:59",
      tagIds: ["t1", "t2"],
    });

    expect(request).toHaveBeenCalledWith(
      "/admin/schedules?page=1&size=20&keyword=alpha&ownerId=u1&startTime=2024-01-01T00%3A00%3A00&endTime=2024-01-31T23%3A59%3A59&tagIds=t1%2Ct2",
    );
  });

  it("separates admin and personal schedule endpoints", async () => {
    const request = vi.fn(async () => ({}));
    const api = createScheduleApi(request as ApiRequest);

    await api.fetchScheduleTagTree();
    await api.createSchedule({ title: "计划", startTime: "a", endTime: "b" });
    await api.deleteAdminSchedule("1");

    expect(request).toHaveBeenNthCalledWith(1, "/schedules/tags/tree");
    expect(request).toHaveBeenNthCalledWith(2, "/schedules", {
      method: "POST",
      body: JSON.stringify({ title: "计划", startTime: "a", endTime: "b" }),
    });
    expect(request).toHaveBeenNthCalledWith(3, "/admin/schedules/1", { method: "DELETE" });
  });
});
