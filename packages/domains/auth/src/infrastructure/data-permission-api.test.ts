import { describe, expect, it, vi } from "vitest";

import type { ApiRequest } from "@workspace/commons/transport";

import { createDataPermissionApi } from "./data-permission-api";

describe("createDataPermissionApi", () => {
  it("builds paged data-permission queries", async () => {
    const request = vi.fn(async () => ({ records: [], total: 0, page: 1, size: 20 }));
    const api = createDataPermissionApi(request as ApiRequest);

    await api.fetchDataPermissionPolicies({ roleId: "r1", resourceId: "res-1" });

    expect(request).toHaveBeenCalledWith(
      "/admin/data-permission-policies?page=1&size=20&roleId=r1&resourceId=res-1",
    );
  });

  it("posts create payloads", async () => {
    const request = vi.fn(async () => ({}));
    const api = createDataPermissionApi(request as ApiRequest);

    await api.createDataPermissionPolicy({
      id: "p1",
      roleId: "r1",
      resourceId: "res-1",
      scopeType: "ALL",
    });

    expect(request).toHaveBeenCalledWith("/admin/data-permission-policies", {
      method: "POST",
      body: JSON.stringify({
        id: "p1",
        roleId: "r1",
        resourceId: "res-1",
        scopeType: "ALL",
      }),
    });
  });
});
