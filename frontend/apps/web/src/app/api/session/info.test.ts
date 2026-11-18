import { beforeEach, describe, expect, it, vi } from "vitest";

import { ApiError } from "@workspace/commons/errors";

const mocks = vi.hoisted(() => ({
  serverFetchMock: vi.fn(),
  getAccessTokenMock: vi.fn(),
  getAnonymousTokenMock: vi.fn(),
}));

vi.mock("@/lib/server/fetch", () => ({
  serverFetch: mocks.serverFetchMock,
}));

vi.mock("@/lib/server/session", () => ({
  getAccessToken: mocks.getAccessTokenMock,
  getAnonymousToken: mocks.getAnonymousTokenMock,
  cookieOptions: { httpOnly: true, path: "/", sameSite: "lax" },
  ANONYMOUS_TOKEN_COOKIE: "drizzlepal_anonymous_token",
  ACCESS_TOKEN_COOKIE: "drizzlepal_access_token",
  REFRESH_TOKEN_COOKIE: "drizzlepal_refresh_token",
}));

import { GET as infoGet } from "@/app/api/session/info/route";

describe("session info route", () => {
  beforeEach(() => {
    mocks.serverFetchMock.mockReset();
    mocks.getAccessTokenMock.mockReset();
    mocks.getAnonymousTokenMock.mockReset();
  });

  it("without an access token issues an anonymous token and returns its grants", async () => {
    // 未登录：先申领匿名访客令牌（POST /auth/anonymous），再用它取权限；
    // 令牌主体是 anonymous.user，权限按「匿名访客」角色实时解析。
    mocks.getAccessTokenMock.mockResolvedValue(null);
    mocks.getAnonymousTokenMock.mockResolvedValue(null);
    mocks.serverFetchMock
      .mockResolvedValueOnce({
        userId: "anonymous.user",
        sessionId: "anonymous-session",
        accessToken: "anon-token",
      })
      .mockResolvedValueOnce({
        userId: "anonymous.user",
        username: "anonymous",
        sessionId: "",
        roleIds: ["anonymous"],
        permissionIds: ["anonymous.permission"],
        resourceIds: ["api.content.public.read", "menu.contents"],
      });

    const response = await infoGet();

    expect(mocks.serverFetchMock).toHaveBeenNthCalledWith(1, "/auth/anonymous", {
      token: "",
      method: "POST",
      allowUnauthorized: true,
    });
    expect(mocks.serverFetchMock).toHaveBeenNthCalledWith(2, "/auth/info", {
      token: "anon-token",
      allowUnauthorized: true,
    });
    expect(response.status).toBe(200);
    expect(response.cookies.get("drizzlepal_anonymous_token")?.value).toBe(
      "anon-token",
    );
    await expect(response.json()).resolves.toMatchObject({
      success: true,
      data: { userId: "anonymous.user" },
    });
  });

  it("reuses an existing anonymous token cookie instead of re-issuing", async () => {
    mocks.getAccessTokenMock.mockResolvedValue(null);
    mocks.getAnonymousTokenMock.mockResolvedValue("cached-anon-token");
    mocks.serverFetchMock.mockResolvedValue({
      userId: "anonymous.user",
      username: "anonymous",
      sessionId: "",
      roleIds: ["anonymous"],
      permissionIds: [],
      resourceIds: ["menu.tools"],
    });

    const response = await infoGet();

    expect(mocks.serverFetchMock).toHaveBeenCalledTimes(1);
    expect(mocks.serverFetchMock).toHaveBeenCalledWith("/auth/info", {
      token: "cached-anon-token",
      allowUnauthorized: true,
    });
    expect(response.status).toBe(200);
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