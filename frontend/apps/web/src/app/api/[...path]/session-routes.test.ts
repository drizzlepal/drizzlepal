import { beforeEach, describe, expect, it, vi } from "vitest";
import { NextRequest, type NextResponse } from "next/server";

const { serverFetchMock } = vi.hoisted(() => ({
  serverFetchMock: vi.fn(),
}));

vi.mock("@/lib/server/http/fetch", () => ({
  serverFetch: serverFetchMock,
}));

import { POST } from "@/app/api/[...path]/route";

const postSession = async (request: NextRequest): Promise<NextResponse> =>
  (await POST(request)) as NextResponse;
import {
  ACCESS_TOKEN_COOKIE,
  REFRESH_TOKEN_COOKIE,
} from "@/lib/server/session/session";

describe("session routes", () => {
  beforeEach(() => {
    serverFetchMock.mockReset();
  });

  it("login route proxies credentials, defaults deviceType and sets cookies", async () => {
    serverFetchMock.mockResolvedValue({
      userId: "u1",
      sessionId: "s1",
      accessToken: "access-1",
      refreshToken: "refresh-1",
      accessTokenExpiresAt: Date.now() + 3600_000,
      refreshTokenExpiresAt: Date.now() + 86_400_000,
    });

    const request = new NextRequest("http://localhost/api/session/login", {
      method: "POST",
      body: JSON.stringify({
        identifier: "admin",
        password: "123456",
        deviceFingerprint: "fp-1",
      }),
      headers: { "Content-Type": "application/json" },
    });

    const response = await postSession(request);

    // 第 1 次调用：登录请求，浏览器指纹作为 deviceId，token 为空且允许匿名
    expect(serverFetchMock).toHaveBeenNthCalledWith(1, "/api/auth/login", {
      method: "POST",
      body: JSON.stringify({
        identifier: "admin",
        password: "123456",
        deviceType: "WEB",
        deviceId: "fp-1",
      }),
      token: null,
      allowUnauthorized: true,
    });
    await expect(response.json()).resolves.toEqual({
      userId: "u1",
      sessionId: "s1",
      username: "admin",
    });
    expect(response.cookies.get(ACCESS_TOKEN_COOKIE)?.value).toBe("access-1");
    expect(response.cookies.get(REFRESH_TOKEN_COOKIE)?.value).toBe("refresh-1");
  });

  it("refresh route returns 401 without refresh token", async () => {
    const request = new NextRequest("http://localhost/api/session/refresh", {
      method: "POST",
    });

    const response = await postSession(request);

    expect(response.status).toBe(401);
    await expect(response.json()).resolves.toEqual({ message: "未找到刷新令牌" });
    expect(serverFetchMock).not.toHaveBeenCalled();
  });

  it("refresh route forwards refresh token and rotates cookies", async () => {
    serverFetchMock.mockResolvedValue({
      accessToken: "access-2",
      refreshToken: "refresh-2",
    });

    const request = new NextRequest("http://localhost/api/session/refresh", {
      method: "POST",
      headers: { cookie: `${REFRESH_TOKEN_COOKIE}=refresh-1` },
    });

    const response = await postSession(request);

    expect(serverFetchMock).toHaveBeenCalledWith("/api/auth/refresh", {
      method: "POST",
      body: JSON.stringify({ refreshToken: "refresh-1" }),
      token: null,
      allowUnauthorized: true,
    });
    await expect(response.json()).resolves.toEqual({ ok: true, accessToken: "access-2" });
    expect(response.cookies.get(ACCESS_TOKEN_COOKIE)?.value).toBe("access-2");
    expect(response.cookies.get(REFRESH_TOKEN_COOKIE)?.value).toBe("refresh-2");
  });

  it("logout route clears cookies even if backend logout fails", async () => {
    serverFetchMock.mockRejectedValue(new Error("boom"));

    const request = new NextRequest("http://localhost/api/session/logout", {
      method: "POST",
      headers: { cookie: `${ACCESS_TOKEN_COOKIE}=access-1` },
    });

    const response = await postSession(request);

    expect(serverFetchMock).toHaveBeenCalledWith("/api/auth/logout", {
      method: "POST",
      token: "access-1",
      allowUnauthorized: true,
    });
    await expect(response.json()).resolves.toEqual({ ok: true });
    expect(response.cookies.get(ACCESS_TOKEN_COOKIE)?.value).toBe("");
    expect(response.cookies.get(REFRESH_TOKEN_COOKIE)?.value).toBe("");
  });

  it("logout-all route clears cookies after calling backend logout-all", async () => {
    serverFetchMock.mockResolvedValue(undefined);

    const request = new NextRequest("http://localhost/api/session/logout-all", {
      method: "POST",
      headers: { cookie: `${ACCESS_TOKEN_COOKIE}=access-1` },
    });

    const response = await postSession(request);

    expect(serverFetchMock).toHaveBeenCalledWith("/api/auth/logout-all", {
      method: "POST",
      token: "access-1",
      allowUnauthorized: true,
    });
    await expect(response.json()).resolves.toEqual({ ok: true });
    expect(response.cookies.get(ACCESS_TOKEN_COOKIE)?.value).toBe("");
    expect(response.cookies.get(REFRESH_TOKEN_COOKIE)?.value).toBe("");
  });
});
