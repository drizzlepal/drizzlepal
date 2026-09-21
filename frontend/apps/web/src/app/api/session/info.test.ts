import { beforeEach, describe, expect, it, vi } from "vitest";

import { ApiError } from "@workspace/commons/errors";

const mocks = vi.hoisted(() => ({
  serverFetchMock: vi.fn(),
  getAccessTokenMock: vi.fn(),
}));

vi.mock("@/lib/server/fetch", () => ({
  serverFetch: mocks.serverFetchMock,
}));

vi.mock("@/lib/server/session", () => ({
  getAccessToken: mocks.getAccessTokenMock,
  ACCESS_TOKEN_COOKIE: "drizzlepal_access_token",
  REFRESH_TOKEN_COOKIE: "drizzlepal_refresh_token",
}));

import { GET as infoGet } from "@/app/api/session/info/route";

describe("session info route", () => {
  beforeEach(() => {
    mocks.serverFetchMock.mockReset();
    mocks.getAccessTokenMock.mockReset();
  });

  it("returns 401 without an access token", async () => {
    mocks.getAccessTokenMock.mockResolvedValue(null);

    const response = await infoGet();

    expect(response.status).toBe(401);
    await expect(response.json()).resolves.toEqual({ message: "当前未登录" });
    expect(mocks.serverFetchMock).not.toHaveBeenCalled();
  });

  it("forwards the access token and returns resource ids", async () => {
    mocks.getAccessTokenMock.mockResolvedValue("access-1");
    mocks.serverFetchMock.mockResolvedValue({
      userId: "u1",
      username: "admin",
      sessionId: "s1",
      roleIds: ["r1"],
      permissionIds: ["permission-1"],
      resourceIds: ["menu.admin.users", "button.admin.users.delete"],
    });

    const response = await infoGet();

    expect(mocks.serverFetchMock).toHaveBeenCalledWith("/auth/info", {
      token: "access-1",
      allowUnauthorized: true,
    });
    await expect(response.json()).resolves.toEqual({
      success: true,
      data: {
        userId: "u1",
        username: "admin",
        sessionId: "s1",
        roleIds: ["r1"],
        permissionIds: ["permission-1"],
        resourceIds: ["menu.admin.users", "button.admin.users.delete"],
      },
    });
  });

  it("propagates backend 401/403 status", async () => {
    mocks.getAccessTokenMock.mockResolvedValue("access-1");
    mocks.serverFetchMock.mockRejectedValue(
      new ApiError("当前用户不存在或访问令牌无效", 401),
    );

    const response = await infoGet();

    expect(response.status).toBe(401);
  });
});