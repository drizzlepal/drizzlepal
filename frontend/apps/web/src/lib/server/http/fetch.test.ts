import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";

const {
  getAccessTokenMock,
  getRefreshTokenMock,
  refreshSessionTokensMock,
  persistSessionTokensMock,
  requestHeadersMock,
} = vi.hoisted(() => ({
  getAccessTokenMock: vi.fn(),
  getRefreshTokenMock: vi.fn(),
  refreshSessionTokensMock: vi.fn(),
  persistSessionTokensMock: vi.fn(),
  requestHeadersMock: new Map<string, string>(),
}));

vi.mock("next/headers", () => ({
  cookies: vi.fn(() => ({
    get: vi.fn(() => undefined),
    getAll: vi.fn(() => []),
  })),
  headers: vi.fn(async () => ({
    get: (name: string) => requestHeadersMock.get(name.toLowerCase()) ?? null,
  })),
}));

vi.mock("@/lib/server/session/session", () => ({
  getAccessToken: getAccessTokenMock,
  // 单元测试里不申领匿名令牌：无登录令牌即视为无身份
  getAnonymousToken: vi.fn(async () => null),
  getRefreshToken: getRefreshTokenMock,
  refreshSessionTokens: refreshSessionTokensMock,
  persistSessionTokens: persistSessionTokensMock,
}));

import { serverFetch } from "@/lib/server/http/fetch";
import { runWithSessionRefreshState } from "@/lib/server/session/refresh-context";

function jsonResponse(body: unknown, init: { ok?: boolean; status?: number } = {}) {
  return {
    ok: init.ok ?? true,
    status: init.status ?? 200,
    text: vi.fn(async () => JSON.stringify(body)),
  };
}

describe("serverFetch", () => {
  beforeEach(() => {
    getAccessTokenMock.mockReset();
    getAccessTokenMock.mockResolvedValue("access-token");
    getRefreshTokenMock.mockReset();
    getRefreshTokenMock.mockResolvedValue(null);
    refreshSessionTokensMock.mockReset();
    refreshSessionTokensMock.mockResolvedValue(null);
    persistSessionTokensMock.mockReset();
    persistSessionTokensMock.mockResolvedValue(undefined);
    requestHeadersMock.clear();
  });

  afterEach(() => {
    vi.restoreAllMocks();
    vi.unstubAllGlobals();
  });

  it("resolves backend urls, injects auth header and unwraps success payloads", async () => {
    const fetchMock = vi.fn().mockResolvedValue(
      jsonResponse({ success: true, data: { records: [{ id: "u1" }] } }),
    );
    vi.stubGlobal("fetch", fetchMock);

    await expect(serverFetch("/admin/users", { method: "POST", body: JSON.stringify({ q: 1 }) })).resolves.toEqual({
      records: [{ id: "u1" }],
    });

    expect(fetchMock).toHaveBeenCalledWith(
      "http://127.0.0.1:9005/api/admin/users",
      expect.objectContaining({
        method: "POST",
        body: JSON.stringify({ q: 1 }),
        cache: "no-store",
        headers: expect.objectContaining({
          Authorization: "Bearer access-token",
          "Content-Type": "application/json",
        }),
      }),
    );
  });

  it("falls back to request Authorization header when access token cookie is absent", async () => {
    getAccessTokenMock.mockResolvedValue(null);
    requestHeadersMock.set("authorization", "Bearer header-token");
    const fetchMock = vi.fn().mockResolvedValue(
      jsonResponse({ success: true, data: { records: [], total: 0, page: 1, size: 20 } }),
    );
    vi.stubGlobal("fetch", fetchMock);

    await serverFetch("/api/message/messages?page=1&size=20");

    expect(fetchMock).toHaveBeenCalledWith(
      "http://127.0.0.1:9005/api/message/messages?page=1&size=20",
      expect.objectContaining({
        headers: expect.objectContaining({
          Authorization: "Bearer header-token",
        }),
      }),
    );
  });

  it("prefers access token cookie over request Authorization header", async () => {
    getAccessTokenMock.mockResolvedValue("cookie-token");
    requestHeadersMock.set("authorization", "Bearer header-token");
    const fetchMock = vi.fn().mockResolvedValue(jsonResponse({ ok: true }));
    vi.stubGlobal("fetch", fetchMock);

    await serverFetch("/api/message/messages?page=1&size=20");

    const [, options] = fetchMock.mock.calls[0] as [
      string,
      RequestInit & { headers: Record<string, string> },
    ];
    expect(options.headers.Authorization).toBe("Bearer cookie-token");
  });

  it("skips json content-type for FormData payloads", async () => {
    const fetchMock = vi.fn().mockResolvedValue(jsonResponse({ ok: true }));
    vi.stubGlobal("fetch", fetchMock);

    const formData = new FormData();
    formData.append("file", new File(["hello"], "a.txt", { type: "text/plain" }));

    await serverFetch("/api/contents/1/attachments", {
      method: "POST",
      body: formData,
    });

    const [, options] = fetchMock.mock.calls[0] as [string, RequestInit & { headers: Record<string, string> }];
    expect(options.headers["Content-Type"]).toBeUndefined();
  });

  it("throws ApiError instead of redirecting when auth is expired", async () => {
    const fetchMock = vi.fn().mockResolvedValue(
      jsonResponse({ message: "当前用户不存在或访问令牌无效" }, { ok: false, status: 403 }),
    );
    vi.stubGlobal("fetch", fetchMock);

    await expect(serverFetch("/api/contents")).rejects.toMatchObject({
      message: "当前用户不存在或访问令牌无效",
      status: 403,
    });
    expect(refreshSessionTokensMock).toHaveBeenCalledWith("");
  });

  it("throws ApiError instead of redirecting when allowUnauthorized is enabled", async () => {
    const fetchMock = vi.fn().mockResolvedValue(
      jsonResponse({ message: "当前用户不存在或访问令牌无效" }, { ok: false, status: 401 }),
    );
    vi.stubGlobal("fetch", fetchMock);

    await expect(
      serverFetch("/api/auth/refresh", { allowUnauthorized: true, token: null }),
    ).rejects.toMatchObject({
      message: "当前用户不存在或访问令牌无效",
      status: 401,
    });
  });

  it("refreshes with the refresh token on auth expiry, retries with the new token and marks the session", async () => {
    getAccessTokenMock.mockResolvedValue("expired-access");
    getRefreshTokenMock.mockResolvedValue("refresh-1");
    refreshSessionTokensMock.mockResolvedValue({
      accessToken: "access-2",
      refreshToken: "refresh-2",
      accessTokenExpiresAt: new Date(Date.now() + 3600_000).toISOString(),
      refreshTokenExpiresAt: new Date(Date.now() + 86400_000).toISOString(),
    });
    const fetchMock = vi
      .fn()
      .mockResolvedValueOnce(
        jsonResponse({ message: "当前用户不存在或访问令牌无效" }, { ok: false, status: 401 }),
      )
      .mockResolvedValueOnce(jsonResponse({ success: true, data: { ok: true } }));
    vi.stubGlobal("fetch", fetchMock);

    const state = { refreshed: false };
    await expect(
      runWithSessionRefreshState(state, () => serverFetch("/api/contents")),
    ).resolves.toEqual({ ok: true });

    expect(refreshSessionTokensMock).toHaveBeenCalledWith("refresh-1");
    expect(persistSessionTokensMock).toHaveBeenCalledWith(
      expect.objectContaining({ accessToken: "access-2", refreshToken: "refresh-2" }),
    );
    expect(state.refreshed).toBe(true);
    expect(fetchMock).toHaveBeenCalledTimes(2);
    expect(fetchMock.mock.calls[0]?.[0]).toBe("http://127.0.0.1:9005/api/contents");
    expect(fetchMock.mock.calls[0]?.[1]).toEqual(
      expect.objectContaining({
        headers: expect.objectContaining({ Authorization: "Bearer expired-access" }),
      }),
    );
    expect(fetchMock.mock.calls[1]?.[0]).toBe("http://127.0.0.1:9005/api/contents");
    expect(fetchMock.mock.calls[1]?.[1]).toEqual(
      expect.objectContaining({
        headers: expect.objectContaining({ Authorization: "Bearer access-2" }),
      }),
    );
  });

  it("retries at most once when refreshed token is still rejected", async () => {
    getAccessTokenMock.mockResolvedValue("expired-access");
    getRefreshTokenMock.mockResolvedValue("refresh-1");
    refreshSessionTokensMock.mockResolvedValue({ accessToken: "access-2" });
    const fetchMock = vi
      .fn()
      .mockResolvedValue(
        jsonResponse({ message: "当前用户不存在或访问令牌无效" }, { ok: false, status: 401 }),
      );
    vi.stubGlobal("fetch", fetchMock);

    await expect(serverFetch("/api/contents")).rejects.toMatchObject({ status: 401 });

    expect(refreshSessionTokensMock).toHaveBeenCalledTimes(1);
    expect(fetchMock).toHaveBeenCalledTimes(2);
  });
});
