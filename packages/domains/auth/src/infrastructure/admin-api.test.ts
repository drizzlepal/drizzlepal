import { describe, expect, it, vi } from "vitest";

import type { ApiRequest } from "@workspace/commons/transport";

import { createAdminApi } from "./admin-api";

describe("createAdminApi", () => {
  it("builds default paged user queries", async () => {
    const request = vi.fn(async () => ({ records: [], total: 0, page: 1, size: 20 }));
    const api = createAdminApi(request as ApiRequest);

    await api.fetchUsers({ keyword: "admin" });

    expect(request).toHaveBeenCalledWith("/admin/users?page=1&size=20&keyword=admin");
  });

  it("posts commands and reads organization tree", async () => {
    const request = vi.fn(async () => ({}));
    const api = createAdminApi(request as ApiRequest);

    await api.createUser({ id: "u1", username: "admin", password: "123456" });
    await api.fetchOrganizationTree();

    expect(request).toHaveBeenNthCalledWith(1, "/admin/users", {
      method: "POST",
      body: JSON.stringify({ id: "u1", username: "admin", password: "123456" }),
    });
    expect(request).toHaveBeenNthCalledWith(2, "/admin/organizations/tree");
  });
});
