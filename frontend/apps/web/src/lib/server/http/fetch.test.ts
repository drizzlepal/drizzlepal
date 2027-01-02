import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";

const { getAccessTokenMock, requestHeadersMock } = vi.hoisted(() => ({
  getAccessTokenMock: vi.fn(),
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
}));

import { serverFetch } from "@/lib/server/http/fetch";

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
    requestHeadersMock.clear();
  });

  afterEach(() => {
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
});
