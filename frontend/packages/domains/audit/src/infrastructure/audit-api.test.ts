import { describe, expect, it, vi } from "vitest";

import type { ApiRequest } from "@workspace/commons/transport";

import { createAuditApi } from "./audit-api";

describe("createAuditApi", () => {
  it("requests the three log pages with query strings", async () => {
    const request = vi.fn(async () => ({ records: [], total: 0, page: 1, size: 20 }));
    const api = createAuditApi(request as ApiRequest);

    await api.fetchOperationLogs({ page: 2, size: 10, result: "FAIL", keyword: "user" });
    await api.fetchAuthAuditLogs({ page: 1, size: 20, eventType: "LOGIN_SUCCESS" });
    await api.fetchRuntimeLogs({ page: 1, size: 20, level: "ERROR" });

    expect(request).toHaveBeenNthCalledWith(
      1,
      "/admin/logs/operations?page=2&size=10&result=FAIL&keyword=user",
    );
    expect(request).toHaveBeenNthCalledWith(
      2,
      "/admin/logs/logins?page=1&size=20&eventType=LOGIN_SUCCESS",
    );
    expect(request).toHaveBeenNthCalledWith(
      3,
      "/admin/logs/runtime?page=1&size=20&level=ERROR",
    );
  });

  it("requests operation detail, trace view and stats", async () => {
    const request = vi.fn(async () => ({}));
    const api = createAuditApi(request as ApiRequest);

    await api.fetchOperationLogDetail("op-1");
    await api.fetchAuditTrace("tr-1");
    await api.fetchAuditStats();
    await api.fetchAuditRegionStats(7);

    expect(request).toHaveBeenNthCalledWith(1, "/admin/logs/operations/op-1");
    expect(request).toHaveBeenNthCalledWith(2, "/admin/logs/trace?traceId=tr-1");
    expect(request).toHaveBeenNthCalledWith(3, "/admin/logs/stats");
    expect(request).toHaveBeenNthCalledWith(4, "/admin/logs/stats/region?days=7");
  });

  it("omits empty filters in query strings", async () => {
    const request = vi.fn(async () => ({ records: [], total: 0, page: 1, size: 20 }));
    const api = createAuditApi(request as ApiRequest);

    await api.fetchAuthAuditLogs({ traceId: "", keyword: undefined });

    expect(request).toHaveBeenCalledWith("/admin/logs/logins?page=1&size=20");
  });
});
