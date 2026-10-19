import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";

const { redirectError, redirectMock, getAccessTokenMock } = vi.hoisted(() => {
  const redirectError = new Error("NEXT_REDIRECT");

  return {
    redirectError,
    redirectMock: vi.fn(() => {
      throw redirectError;
    }),
    getAccessTokenMock: vi.fn(),
  };
});

vi.mock("next/navigation", () => ({
  redirect: redirectMock,
}));

vi.mock("next/headers", () => ({
  cookies: vi.fn(() => ({
    get: vi.fn(() => undefined),
    getAll: vi.fn(() => []),
  })),
}));

vi.mock("@/lib/server/session", () => ({
  getAccessToken: getAccessTokenMock,
}));

import { serverFetch } from "@/lib/server/fetch";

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
    redirectMock.mockClear();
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
      "http://127.0.0.1:8088/api/admin/users",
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

  it("redirects to login when auth is expired and allowUnauthorized is false", async () => {
    const fetchMock = vi.fn().mockResolvedValue(
      jsonResponse({ message: "当前用户不存在或访问令牌无效" }, { ok: false, status: 403 }),
    );
    vi.stubGlobal("fetch", fetchMock);

    await expect(serverFetch("/api/contents")).rejects.toBe(redirectError);
    expect(redirectMock).toHaveBeenCalledWith("/login?reason=expired");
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
    expect(redirectMock).not.toHaveBeenCalled();
  });
});
