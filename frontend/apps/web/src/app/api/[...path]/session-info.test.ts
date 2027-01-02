import { beforeEach, describe, expect, it, vi } from "vitest";

import { ApiError } from "@workspace/commons/errors";

const mocks = vi.hoisted(() => ({
  serverFetchMock: vi.fn(),
  getAccessTokenMock: vi.fn(),
  getAnonymousTokenMock: vi.fn(),
  getRefreshTokenMock: vi.fn(),
}));

vi.mock("@/lib/server/http/fetch", () => ({
  serverFetch: mocks.serverFetchMock,
}));

vi.mock("@/lib/server/session/session", () => ({
  getAccessToken: mocks.getAccessTokenMock,
  getAnonymousToken: mocks.getAnonymousTokenMock,
  getRefreshToken: mocks.getRefreshTokenMock,
  refreshSessionTokens: async (
    refreshToken: string,
    refresh: (token: string) => Promise<unknown>,
  ) => {
    try {
      return await refresh(refreshToken);
    } catch {
      return null;
    }
  },
  cookieOptions: { httpOnly: true, path: "/", sameSite: "lax" },
  accessTokenCookieOptions: { httpOnly: true, path: "/", sameSite: "lax", maxAge: 43200 },
  refreshTokenCookieOptions: { httpOnly: true, path: "/", sameSite: "lax", maxAge: 2592000 },
  expiredCookieOptions: { httpOnly: true, path: "/", sameSite: "lax", maxAge: 0 },
  cookieMaxAgeFrom: () => 3600,
  ANONYMOUS_TOKEN_COOKIE: "drizzlepal_anonymous_token",
  ACCESS_TOKEN_COOKIE: "drizzlepal_access_token",
  REFRESH_TOKEN_COOKIE: "drizzlepal_refresh_token",
}));

import { NextRequest, type NextResponse } from "next/server";

import { GET } from "@/app/api/[...path]/route";

const infoGet = async (): Promise<NextResponse> =>
  (await GET(new NextRequest("http://localhost/api/session/info"))) as NextResponse;

describe("session info route", () => {
  beforeEach(() => {
    mocks.serverFetchMock.mockReset();
    mocks.getAccessTokenMock.mockReset();
    mocks.getAnonymousTokenMock.mockReset();
    mocks.getRefreshTokenMock.mockReset();
    mocks.getRefreshTokenMock.mockResolvedValue(null);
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
    mocks.getAnonymousTokenMock.mockResolvedValue(null);
    mocks.serverFetchMock.mockRejectedValue(
      new ApiError("当前用户不存在或访问令牌无效", 401),
    );

    const response = await infoGet();

    expect(response.status).toBe(401);
  });

  it("clears expired session cookies and falls back to anonymous guest", async () => {
    mocks.getAccessTokenMock.mockResolvedValue("expired-access");
    mocks.getAnonymousTokenMock.mockResolvedValue("anon-token");
    mocks.serverFetchMock
      .mockRejectedValueOnce(new ApiError("当前用户不存在或访问令牌无效", 401))
      .mockResolvedValueOnce({
        userId: "anonymous.user",
        username: "anonymous",
        roleIds: ["anonymous"],
        permissionIds: [],
        resourceIds: ["menu.contents"],
      });

    const response = await infoGet();

    expect(response.status).toBe(200);
    expect(response.cookies.get("drizzlepal_access_token")?.value).toBe("");
    expect(response.cookies.get("drizzlepal_refresh_token")?.value).toBe("");
    await expect(response.json()).resolves.toMatchObject({
      success: true,
      data: { userId: "anonymous.user", resourceIds: ["menu.contents"] },
    });
  });

  it("clears cookies and falls back to anonymous guest when refresh token is dead", async () => {
    mocks.getAccessTokenMock.mockResolvedValue("expired-access");
    mocks.getAnonymousTokenMock.mockResolvedValue("anon-token");
    mocks.getRefreshTokenMock.mockResolvedValue("dead-refresh");
    mocks.serverFetchMock
      .mockRejectedValueOnce(new ApiError("当前用户不存在或访问令牌无效", 401))
      .mockRejectedValueOnce(new ApiError("refresh token invalid", 401))
      .mockResolvedValueOnce({
        userId: "anonymous.user",
        username: "anonymous",
        roleIds: ["anonymous"],
        permissionIds: [],
        resourceIds: ["menu.contents"],
      });

    const response = await infoGet();

    expect(response.status).toBe(200);
    expect(response.cookies.get("drizzlepal_access_token")?.value).toBe("");
    expect(response.cookies.get("drizzlepal_refresh_token")?.value).toBe("");
    await expect(response.json()).resolves.toMatchObject({
      success: true,
      data: { userId: "anonymous.user", resourceIds: ["menu.contents"] },
    });
  });

  it("refreshes an expired access token with the refresh token", async () => {
    mocks.getAccessTokenMock.mockResolvedValue("expired-access");
    mocks.getRefreshTokenMock.mockResolvedValue("refresh-1");
    mocks.serverFetchMock
      .mockRejectedValueOnce(new ApiError("当前用户不存在或访问令牌无效", 401))
      .mockResolvedValueOnce({
        userId: "u1",
        sessionId: "s1",
        accessToken: "access-2",
        refreshToken: "refresh-2",
        accessTokenExpiresAt: new Date(Date.now() + 3600_000).toISOString(),
        refreshTokenExpiresAt: new Date(Date.now() + 86400_000).toISOString(),
      })
      .mockResolvedValueOnce({
        userId: "u1",
        username: "admin",
        sessionId: "s1",
        resourceIds: ["menu.admin.users"],
      })
      .mockResolvedValueOnce(null);

    const response = await infoGet();

    expect(response.status).toBe(200);
    expect(mocks.serverFetchMock).toHaveBeenNthCalledWith(2, "/api/auth/refresh", {
      method: "POST",
      body: JSON.stringify({ refreshToken: "refresh-1" }),
      token: null,
      allowUnauthorized: true,
    });
    expect(response.cookies.get("drizzlepal_access_token")?.value).toBe("access-2");
    expect(response.cookies.get("drizzlepal_refresh_token")?.value).toBe("refresh-2");
    await expect(response.json()).resolves.toMatchObject({
      success: true,
      data: { userId: "u1", resourceIds: ["menu.admin.users"] },
    });
  });

  it("renews the session with refresh token when the access token cookie is gone", async () => {
    // 访问令牌 Cookie 到期被浏览器删除后仅剩刷新令牌：应先用刷新令牌续期，
    // 而不是因为 access token 缺失直接回落匿名访客。
    mocks.getAccessTokenMock.mockResolvedValue(null);
    mocks.getRefreshTokenMock.mockResolvedValue("refresh-1");
    mocks.serverFetchMock
      .mockResolvedValueOnce({
        userId: "u1",
        sessionId: "s1",
        accessToken: "access-2",
        refreshToken: "refresh-2",
        accessTokenExpiresAt: new Date(Date.now() + 3600_000).toISOString(),
        refreshTokenExpiresAt: new Date(Date.now() + 86400_000).toISOString(),
      })
      .mockResolvedValueOnce({
        userId: "u1",
        username: "admin",
        sessionId: "s1",
        resourceIds: ["menu.auth", "menu.admin.overview"],
      })
      .mockResolvedValueOnce(null);

    const response = await infoGet();

    expect(response.status).toBe(200);
    expect(mocks.serverFetchMock).toHaveBeenNthCalledWith(1, "/api/auth/refresh", {
      method: "POST",
      body: JSON.stringify({ refreshToken: "refresh-1" }),
      token: null,
      allowUnauthorized: true,
    });
    expect(mocks.serverFetchMock).toHaveBeenNthCalledWith(2, "/auth/info", {
      token: "access-2",
      allowUnauthorized: true,
    });
    expect(mocks.getAnonymousTokenMock).not.toHaveBeenCalled();
    expect(mocks.serverFetchMock).not.toHaveBeenCalledWith(
      "/auth/anonymous",
      expect.anything(),
    );
    expect(response.cookies.get("drizzlepal_access_token")?.value).toBe("access-2");
    expect(response.cookies.get("drizzlepal_refresh_token")?.value).toBe("refresh-2");
    expect(response.headers.get("set-cookie")).toContain("Max-Age=3600");
    await expect(response.json()).resolves.toMatchObject({
      success: true,
      data: {
        userId: "u1",
        resourceIds: ["menu.auth", "menu.admin.overview"],
      },
    });
  });

  it("clears cookies when the access token cookie is gone and the refresh token is dead", async () => {
    mocks.getAccessTokenMock.mockResolvedValue(null);
    mocks.getRefreshTokenMock.mockResolvedValue("dead-refresh");
    mocks.getAnonymousTokenMock.mockResolvedValue("anon-token");
    mocks.serverFetchMock
      .mockRejectedValueOnce(new ApiError("refresh token invalid", 401))
      .mockResolvedValueOnce({
        userId: "anonymous.user",
        username: "anonymous",
        roleIds: ["anonymous"],
        permissionIds: [],
        resourceIds: ["menu.tools"],
      });

    const response = await infoGet();

    expect(response.status).toBe(200);
    expect(response.cookies.get("drizzlepal_access_token")?.value).toBe("");
    expect(response.cookies.get("drizzlepal_refresh_token")?.value).toBe("");
    await expect(response.json()).resolves.toMatchObject({
      success: true,
      data: { userId: "anonymous.user", resourceIds: ["menu.tools"] },
    });
  });
});