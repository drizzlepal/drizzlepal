import { afterEach, describe, expect, it, vi } from "vitest";
import { NextRequest } from "next/server";

import { proxyBackendRequest, resolveBackendPath } from "@/lib/server/http/backend-proxy";

describe("resolveBackendPath", () => {
  it.each([
    ["/api/canvases/shared", "/api/canvases/shared"],
    ["/api/crypto/public-key", "/api/crypto/public-key"],
    ["/api/resources/r1", "/auth/resources/r1"],
    ["/api/permissions/p1", "/auth/permissions/p1"],
    ["/api/roles/r1", "/auth/roles/r1"],
    ["/api/users/u1", "/auth/users/u1"],
    ["/api/auth/me", "/api/auth/me"],
    ["/api/contents/c1/attachments/a1/raw", "/api/contents/c1/attachments/a1/raw"],
    ["/api/admin/logs/stats", "/api/admin/logs/stats"],
    ["/api/tags/t1", "/tag/t1"],
    ["/api/tag-categories/tree", "/tag/categories/tree"],
    ["/api/settings/effective", "/auth/settings/effective"],
    ["/api/documents/d1", "/content/documents/d1"],
    ["/api/task-center/tasks", "/api/admin/task-center/tasks"],
    ["/api/files/proxy/bucket/a.png", "/content/files/proxy/bucket/a.png"],
    ["/api/attachments/a1", "/content/attachments/a1"],
    ["/api/tools/execute", "/api/tools/execute"],
    ["/api/resumes/r1/attachments/a1/raw", "/api/resumes/r1/attachments/a1/raw"],
  ])("maps %s to %s", (input, expected) => {
    expect(resolveBackendPath(input)).toBe(expected);
  });

  it("returns null for non-API paths including legacy /tool", () => {
    expect(resolveBackendPath("/contents")).toBeNull();
    expect(resolveBackendPath("/tool/demo")).toBeNull();
  });
});

describe("proxyBackendRequest", () => {
  afterEach(() => {
    vi.restoreAllMocks();
    vi.unstubAllGlobals();
  });

  it("forwards mapped path, query and auth/device fingerprint/trace headers", async () => {
    const fetchMock = vi.fn().mockResolvedValue(
      new Response("ok", {
        status: 200,
        headers: {
          "content-type": "text/plain",
          "content-length": "2",
          "x-upstream": "1",
        },
      }),
    );
    vi.stubGlobal("fetch", fetchMock);

    const request = new NextRequest("http://localhost/api/tags/1?keyword=abc", {
      method: "GET",
      headers: {
        cookie: [
          "drizzlepal_access_token=access-1",
          "drizzlepal_device_id=device-1",
          "drizzlepal_device_fingerprint=fp-1",
          "drizzlepal_trace_id=trace-1",
          "drizzlepal_user_agent=Agent%2F1",
          "drizzlepal_client_ip=1.2.3.4",
        ].join("; "),
      },
    });

    const response = await proxyBackendRequest(request);

    expect(fetchMock).toHaveBeenCalledTimes(1);
    const [url, init] = fetchMock.mock.calls[0] as [string, RequestInit];
    expect(url).toBe("http://127.0.0.1:9005/tag/1?keyword=abc");
    expect(init.method).toBe("GET");

    const headers = init.headers as Headers;
    expect(headers.get("authorization")).toBe("Bearer access-1");
    // 设备标识已合并为单一浏览器指纹，不再转发旧的 x-device-id
    expect(headers.get("x-device-id")).toBeNull();
    expect(headers.get("x-device-fingerprint")).toBe("fp-1");
    expect(headers.get("x-trace-id")).toBe("trace-1");
    expect(headers.get("user-agent")).toBe("Agent/1");
    expect(headers.get("x-forwarded-for")).toBe("1.2.3.4");
    expect(headers.get("cookie")).toBeNull();

    expect(response.status).toBe(200);
    expect(response.headers.get("x-upstream")).toBe("1");
    expect(response.headers.get("content-length")).toBeNull();
    await expect(response.text()).resolves.toBe("ok");
  });

  it("falls back to anonymous token cookie", async () => {
    const fetchMock = vi.fn().mockResolvedValue(new Response("{}", { status: 200 }));
    vi.stubGlobal("fetch", fetchMock);

    const request = new NextRequest("http://localhost/api/canvases/shared", {
      headers: { cookie: "drizzlepal_anonymous_token=anon-1" },
    });

    await proxyBackendRequest(request);

    const init = fetchMock.mock.calls[0]?.[1] as RequestInit;
    expect((init.headers as Headers).get("authorization")).toBe("Bearer anon-1");
  });

  it("streams POST body to upstream and preserves explicit target path", async () => {
    const fetchMock = vi.fn().mockResolvedValue(new Response("created", { status: 201 }));
    vi.stubGlobal("fetch", fetchMock);

    const request = new NextRequest("http://localhost/api/public/share/token-1", {
      method: "POST",
      body: "payload",
      headers: { "Content-Type": "text/plain" },
    });

    const response = await proxyBackendRequest(request, "/api/public/share/token-1");

    const [url, init] = fetchMock.mock.calls[0] as [
      string,
      RequestInit & { duplex?: "half" },
    ];
    expect(url).toBe("http://127.0.0.1:9005/api/public/share/token-1");
    expect(init.method).toBe("POST");
    expect(init.duplex).toBe("half");
    expect(init.body).toBeInstanceOf(ReadableStream);
    expect((init.headers as Headers).get("content-type")).toBe("text/plain");
    expect(response.status).toBe(201);
    await expect(response.text()).resolves.toBe("created");
  });

  it("returns 502 when upstream fetch fails", async () => {
    vi.stubGlobal("fetch", vi.fn().mockRejectedValue(new TypeError("fetch failed")));

    const request = new NextRequest("http://localhost/api/canvases/shared");
    const response = await proxyBackendRequest(request);

    expect(response.status).toBe(502);
    await expect(response.json()).resolves.toEqual({ message: "后端服务不可用" });
  });

  it("returns 404 for unsupported paths", async () => {
    const request = new NextRequest("http://localhost/not-api/path");
    const response = await proxyBackendRequest(request);

    expect(response.status).toBe(404);
  });
});
