import { beforeEach, describe, expect, it, vi } from "vitest";

const { serverFetchMock } = vi.hoisted(() => ({
  serverFetchMock: vi.fn(),
}));

vi.mock("@/lib/server/fetch", () => ({
  serverFetch: serverFetchMock,
}));

import { createContent, fetchContentPage } from "@/lib/content-api";
import { createUser, fetchUsers } from "@/lib/admin-api";

describe("web api bindings", () => {
  beforeEach(() => {
    serverFetchMock.mockReset();
    serverFetchMock.mockResolvedValue({ ok: true });
  });

  it("binds content domain infrastructure to serverFetch", async () => {
    await fetchContentPage({ keyword: "alpha", tagIds: ["t1", "t2"] });
    await createContent({ title: "标题", type: "NOTE" });

    expect(serverFetchMock).toHaveBeenNthCalledWith(
      1,
      "/api/contents?page=1&size=20&keyword=alpha&tagIds=t1%2Ct2",
    );
    expect(serverFetchMock).toHaveBeenNthCalledWith(2, "/api/contents", {
      method: "POST",
      body: JSON.stringify({ title: "标题", type: "NOTE" }),
    });
  });

  it("binds auth domain infrastructure to serverFetch", async () => {
    await fetchUsers({ keyword: "admin" });
    await createUser({ id: "u1", username: "admin", password: "123456" });

    expect(serverFetchMock).toHaveBeenNthCalledWith(
      1,
      "/admin/users?page=1&size=20&keyword=admin",
    );
    expect(serverFetchMock).toHaveBeenNthCalledWith(2, "/admin/users", {
      method: "POST",
      body: JSON.stringify({ id: "u1", username: "admin", password: "123456" }),
    });
  });
});
