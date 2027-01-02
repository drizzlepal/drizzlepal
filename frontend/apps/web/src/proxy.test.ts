import { NextRequest } from "next/server";
import { afterEach, describe, expect, it, vi } from "vitest";

import { proxy } from "./proxy";
import { SESSION_REFRESHED_HEADER } from "./lib/client/session-events";

function expiredJwt(): string {
  const payload = Buffer.from(JSON.stringify({ exp: 1 })).toString("base64url");
  return `header.${payload}.signature`;
}

describe("proxy fingerprint resolution", () => {
  afterEach(() => {
    vi.restoreAllMocks();
    vi.unstubAllGlobals();
  });

  it("preserves incoming x-device-fingerprint header when fingerprint cookie is absent", async () => {
    const request = new NextRequest("http://localhost/api/bff/message/fetchMessages", {
      method: "POST",
      headers: { "x-device-fingerprint": "fp-1" },
    });

    const response = await proxy(request);

    expect(response.headers.get("x-middleware-request-x-device-fingerprint")).toBe("fp-1");
    expect(response.headers.get("set-cookie")).toContain(
      "drizzlepal_device_fingerprint=fp-1",
    );
  });

  it("generates a new fingerprint when both cookie and header are absent", async () => {
    const request = new NextRequest("http://localhost/api/bff/message/fetchMessages", {
      method: "POST",
    });

    const response = await proxy(request);

    expect(response.headers.get("x-middleware-request-x-device-fingerprint")).toMatch(
      /^[0-9a-f-]{36}$/,
    );
  });

  it("forwards refreshed tokens to downstream SSR and marks the response", async () => {
    const fetchMock = vi.fn().mockResolvedValue(
      new Response(
        JSON.stringify({
          userId: "u1",
          sessionId: "s1",
          accessToken: "new-access",
          accessTokenExpiresAt: new Date(Date.now() + 3600_000).toISOString(),
          refreshToken: "new-refresh",
          refreshTokenExpiresAt: new Date(Date.now() + 86400_000).toISOString(),
        }),
        { status: 200, headers: { "Content-Type": "application/json" } },
      ),
    );
    vi.stubGlobal("fetch", fetchMock);

    const request = new NextRequest("http://localhost/contents", {
      headers: {
        cookie: [
          `drizzlepal_access_token=${expiredJwt()}`,
          "drizzlepal_refresh_token=refresh-1",
          "drizzlepal_theme=dark",
        ].join("; "),
      },
    });

    const response = await proxy(request);

    expect(fetchMock).toHaveBeenCalledWith(
      "http://127.0.0.1:9005/api/auth/refresh",
      expect.objectContaining({ method: "POST" }),
    );
    expect(response.headers.get(SESSION_REFRESHED_HEADER)).toBe("1");
    const setCookie = response.headers.get("set-cookie") ?? "";
    expect(setCookie).toContain("drizzlepal_access_token=new-access");
    expect(setCookie).toContain("drizzlepal_refresh_token=new-refresh");
    const forwardedCookie = response.headers.get("x-middleware-request-cookie") ?? "";
    expect(forwardedCookie).toContain("drizzlepal_access_token=new-access");
    expect(forwardedCookie).toContain("drizzlepal_refresh_token=new-refresh");
    expect(forwardedCookie).toContain("drizzlepal_theme=dark");
  });
});
