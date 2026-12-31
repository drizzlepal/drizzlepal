import { afterEach, describe, expect, it, vi } from "vitest";

import { fetchWithAuthRefresh } from "@/lib/client/fetch-with-auth-refresh";

describe("client-fetch", () => {
  afterEach(() => {
    vi.restoreAllMocks();
    vi.unstubAllGlobals();
  });

  it("refreshes via same-origin /api/session/refresh and retries once", async () => {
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
  });
});
