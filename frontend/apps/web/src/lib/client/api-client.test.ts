import { afterEach, describe, expect, it, vi } from "vitest";

import { ApiError } from "@workspace/commons/errors";

import { createServerApiClient } from "@/lib/client/api-client";
import { SESSION_REFRESHED_EVENT } from "@/lib/client/session-events";

describe("api-client browser 401 refresh", () => {
  afterEach(() => {
    vi.restoreAllMocks();
    vi.unstubAllGlobals();
  });

  it("refreshes and retries once when BFF envelope returns unauthorized", async () => {
    const listener = vi.fn();
    window.addEventListener(SESSION_REFRESHED_EVENT, listener);
    let bffCalls = 0;
    const fetchMock = vi.fn(async (input: RequestInfo | URL) => {
      const url = String(input);
      if (url === "/api/session/refresh") {
        return new Response(JSON.stringify({ ok: true, accessToken: "access-2" }), {
          status: 200,
          headers: { "Content-Type": "application/json" },
        });
      }
      bffCalls += 1;
      if (bffCalls === 1) {
        return new Response(
          JSON.stringify({
            ok: false,
            error: { name: "ApiError", message: "当前用户不存在或访问令牌无效", status: 401 },
          }),
          { status: 200, headers: { "Content-Type": "application/json" } },
        );
      }
      return new Response(JSON.stringify({ ok: true, value: { items: [1] } }), {
        status: 200,
        headers: { "Content-Type": "application/json" },
      });
    });
    vi.stubGlobal("fetch", fetchMock);

    const client = createServerApiClient<{
      fetchContentPage: (args: unknown) => Promise<{ items: number[] }>;
    }>("content");
    const value = await client.fetchContentPage({ page: 1 });

    expect(value).toEqual({ items: [1] });
    expect(bffCalls).toBe(2);
    expect(fetchMock.mock.calls.map((call) => call[0])).toEqual([
      "/api/bff/content/fetchContentPage",
      "/api/session/refresh",
      "/api/bff/content/fetchContentPage",
    ]);
    expect(listener).toHaveBeenCalledTimes(1);
    window.removeEventListener(SESSION_REFRESHED_EVENT, listener);
  });

  it("throws ApiError without retrying when refresh fails", async () => {
    const listener = vi.fn();
    window.addEventListener(SESSION_REFRESHED_EVENT, listener);
    const fetchMock = vi
      .fn()
      .mockResolvedValueOnce(new Response(null, { status: 401 }))
      .mockResolvedValueOnce(new Response(null, { status: 500 }));
    vi.stubGlobal("fetch", fetchMock);

    const client = createServerApiClient<{
      fetchContentPage: (args: unknown) => Promise<unknown>;
    }>("content");

    await expect(client.fetchContentPage({})).rejects.toBeInstanceOf(ApiError);
    expect(fetchMock).toHaveBeenCalledTimes(2);
    expect(listener).not.toHaveBeenCalled();
    window.removeEventListener(SESSION_REFRESHED_EVENT, listener);
  });
});
