import { afterEach, describe, expect, it, vi } from "vitest";

import { fetchWithAuthRefresh } from "@/lib/client/fetch-with-auth-refresh";
import { SESSION_REFRESHED_EVENT } from "@/lib/client/session-events";

describe("client-fetch", () => {
  afterEach(() => {
    vi.restoreAllMocks();
    vi.unstubAllGlobals();
  });

  it("refreshes via same-origin /api/session/refresh, retries once and notifies session refresh", async () => {
    const listener = vi.fn();
    window.addEventListener(SESSION_REFRESHED_EVENT, listener);
    const fetchMock = vi
      .fn()
      .mockResolvedValueOnce(new Response(null, { status: 401 }))
      .mockResolvedValueOnce(
        new Response(JSON.stringify({ ok: true }), {
          status: 200,
          headers: { "Content-Type": "application/json" },
        }),
      )
      .mockResolvedValueOnce(new Response("ok", { status: 200 }));
    vi.stubGlobal("fetch", fetchMock);

    const response = await fetchWithAuthRefresh("/api/canvases/shared");

    expect(response.status).toBe(200);
    expect(fetchMock).toHaveBeenCalledTimes(3);
    expect(fetchMock.mock.calls[0]?.[0]).toBe("/api/canvases/shared");
    expect(fetchMock.mock.calls[1]).toEqual([
      "/api/session/refresh",
      expect.objectContaining({ method: "POST", credentials: "include" }),
    ]);
    expect(fetchMock.mock.calls[2]?.[0]).toBe("/api/canvases/shared");
    for (const call of fetchMock.mock.calls) {
      expect(String(call[0])).not.toContain("9005");
    }
    expect(listener).toHaveBeenCalledTimes(1);
    window.removeEventListener(SESSION_REFRESHED_EVENT, listener);
  });

  it("coalesces concurrent 401 refreshes into a single refresh request", async () => {
    const listener = vi.fn();
    window.addEventListener(SESSION_REFRESHED_EVENT, listener);
    const seen = new Map<string, number>();
    let refreshCalls = 0;
    const fetchMock = vi.fn(async (input: RequestInfo | URL) => {
      const url = String(input);
      if (url === "/api/session/refresh") {
        refreshCalls += 1;
        return new Response(JSON.stringify({ ok: true }), { status: 200 });
      }
      const count = (seen.get(url) ?? 0) + 1;
      seen.set(url, count);
      return count === 1 ? new Response(null, { status: 401 }) : new Response("ok", { status: 200 });
    });
    vi.stubGlobal("fetch", fetchMock);

    const [first, second] = await Promise.all([
      fetchWithAuthRefresh("/api/canvases/a"),
      fetchWithAuthRefresh("/api/canvases/b"),
    ]);

    expect(first.status).toBe(200);
    expect(second.status).toBe(200);
    expect(refreshCalls).toBe(1);
    expect(fetchMock).toHaveBeenCalledTimes(5);
    expect(listener).toHaveBeenCalledTimes(1);
    window.removeEventListener(SESSION_REFRESHED_EVENT, listener);
  });

  it("does not retry or notify when refresh fails", async () => {
    const listener = vi.fn();
    window.addEventListener(SESSION_REFRESHED_EVENT, listener);
    const fetchMock = vi
      .fn()
      .mockResolvedValueOnce(new Response(null, { status: 401 }))
      .mockResolvedValueOnce(new Response(null, { status: 401 }));
    vi.stubGlobal("fetch", fetchMock);

    const response = await fetchWithAuthRefresh("/api/canvases/shared");

    expect(response.status).toBe(401);
    expect(fetchMock).toHaveBeenCalledTimes(2);
    expect(listener).not.toHaveBeenCalled();
    window.removeEventListener(SESSION_REFRESHED_EVENT, listener);
  });
});
