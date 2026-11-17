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

  it("without an access token still asks the backend for the anonymous principal", async () => {
    // 未登录不再直接 401：后端按 users.id = anonymous.user 解析「匿名访客」角色的资源码，
    // 前端据此渲染游客可见的菜单，与后端鉴权共用同一份资源码。
    mocks.getAccessTokenMock.mockResolvedValue(null);
    mocks.serverFetchMock.mockResolvedValue({
      userId: "anonymous.user",
      username: "anonymous",
      sessionId: "",
      roleIds: ["anonymous"],
      permissionIds: ["anonymous.permission"],
      resourceIds: ["api.content.public.read", "menu.contents"],
    });

    const response = await infoGet();

    expect(mocks.serverFetchMock).toHaveBeenCalledWith("/auth/info", {
      token: "",
      allowUnauthorized: true,
    });
    expect(response.status).toBe(200);
    await expect(response.json()).resolves.toEqual({
      success: true,
      data: {
        userId: "anonymous.user",
        username: "anonymous",
        sessionId: "",
        roleIds: ["anonymous"],
        permissionIds: ["anonymous.permission"],
        resourceIds: ["api.content.public.read", "menu.contents"],
      },
    });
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