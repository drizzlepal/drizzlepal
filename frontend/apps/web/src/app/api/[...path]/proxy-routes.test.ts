import { afterEach, describe, expect, it, vi } from "vitest";
import { access, mkdtemp, readFile, rm } from "node:fs/promises";
import { tmpdir } from "node:os";
import { join } from "node:path";
import { NextRequest } from "next/server";

import { DELETE, GET as apiGet, POST as apiPost } from "@/app/api/[...path]/route";

describe("unified API dispatcher route handlers", () => {
  afterEach(() => {
    vi.restoreAllMocks();
    vi.unstubAllGlobals();
  });

  it("catch-all /api route proxies mapped path to gateway", async () => {
    const fetchMock = vi.fn().mockResolvedValue(new Response("[]", { status: 200 }));
    vi.stubGlobal("fetch", fetchMock);

    const response = await apiGet(new NextRequest("http://localhost/api/users/u1?x=1"));

    expect(fetchMock).toHaveBeenCalledWith(
      "http://127.0.0.1:9005/auth/users/u1?x=1",
      expect.any(Object),
    );
    await expect(response.text()).resolves.toBe("[]");
  });

  it("does not proxy legacy /tool paths to gateway", async () => {
    const fetchMock = vi.fn();
    vi.stubGlobal("fetch", fetchMock);

    const response = await apiGet(new NextRequest("http://localhost/tool/demo"));

    expect(response.status).toBe(404);
    expect(fetchMock).not.toHaveBeenCalled();
  });

  it("public share strategy proxies token path to gateway", async () => {
    const fetchMock = vi.fn().mockResolvedValue(
      new Response(JSON.stringify({ title: "hi" }), {
        status: 200,
        headers: { "Content-Type": "application/json" },
      }),
    );
    vi.stubGlobal("fetch", fetchMock);

    const response = await apiGet(
      new NextRequest("http://localhost/api/public/share/tok%20en"),
    );

    expect(fetchMock).toHaveBeenCalledWith(
      "http://127.0.0.1:9005/api/public/share/tok%20en",
      expect.any(Object),
    );
    await expect(response.json()).resolves.toEqual({ title: "hi" });
  });

  it("returns 404 for unknown actions under reserved prefixes without hitting gateway", async () => {
    const fetchMock = vi.fn();
    vi.stubGlobal("fetch", fetchMock);

    const sessionResponse = await apiGet(
      new NextRequest("http://localhost/api/session/unknown"),
    );
    const bffResponse = await apiGet(new NextRequest("http://localhost/api/bff/a"));
    const shareResponse = await apiGet(
      new NextRequest("http://localhost/api/public/share/a/b"),
    );

    expect(sessionResponse.status).toBe(404);
    expect(bffResponse.status).toBe(404);
    expect(shareResponse.status).toBe(404);
    expect(fetchMock).not.toHaveBeenCalled();
  });

  it("returns 405 with Allow header for unsupported methods on matched routes", async () => {
    const fetchMock = vi.fn().mockResolvedValue(new Response("unexpected"));
    vi.stubGlobal("fetch", fetchMock);

    const response = await DELETE(
      new NextRequest("http://localhost/api/session/info", { method: "DELETE" }),
    );

    expect(response.status).toBe(405);
    expect(response.headers.get("allow")).toBe("GET");
    expect(fetchMock).not.toHaveBeenCalled();
  });

  it("returns 405 for non-POST on BFF route", async () => {
    const fetchMock = vi.fn();
    vi.stubGlobal("fetch", fetchMock);

    const response = await apiGet(
      new NextRequest("http://localhost/api/bff/content/fetchContentPage"),
    );

    expect(response.status).toBe(405);
    expect(response.headers.get("allow")).toBe("POST");
    expect(fetchMock).not.toHaveBeenCalled();
  });

  it("writes exactly one log under the matched strategy scope", async () => {
    const dir = await mkdtemp(join(tmpdir(), "drizzlepal-route-log-"));
    const previous = process.env.API_LOG_DIR;
    process.env.API_LOG_DIR = dir;
    try {
      const fetchMock = vi.fn().mockResolvedValue(new Response("ok", { status: 200 }));
      vi.stubGlobal("fetch", fetchMock);

      await apiGet(
        new NextRequest("http://localhost/api/crypto/public-key", {
          headers: { "x-trace-id": "trace-gateway" },
        }),
      );

      const content = await readFile(join(dir, "gateway-proxy", "info.log"), "utf8");
      const lines = content.trim().split("\n");
      expect(lines).toHaveLength(1);
      expect(JSON.parse(lines[0]!)).toMatchObject({
        scope: "gateway-proxy",
        traceId: "trace-gateway",
        status: 200,
      });
      await expect(access(join(dir, "api-route"))).rejects.toThrow();
    } finally {
      if (previous === undefined) delete process.env.API_LOG_DIR;
      else process.env.API_LOG_DIR = previous;
      await rm(dir, { recursive: true, force: true });
    }
  });

  it("logs session strategy requests once under session scope", async () => {
    const dir = await mkdtemp(join(tmpdir(), "drizzlepal-route-log-"));
    const previous = process.env.API_LOG_DIR;
    process.env.API_LOG_DIR = dir;
    try {
      const response = await apiPost(
        new NextRequest("http://localhost/api/session/refresh", { method: "POST" }),
      );

      expect(response.status).toBe(401);
      const content = await readFile(join(dir, "session", "warn.log"), "utf8");
      const lines = content.trim().split("\n");
      expect(lines).toHaveLength(1);
      expect(JSON.parse(lines[0]!)).toMatchObject({
        scope: "session",
        status: 401,
      });
      await expect(access(join(dir, "api-route"))).rejects.toThrow();
    } finally {
      if (previous === undefined) delete process.env.API_LOG_DIR;
      else process.env.API_LOG_DIR = previous;
      await rm(dir, { recursive: true, force: true });
    }
  });

  it("logs unmatched reserved paths once under api-route scope", async () => {
    const dir = await mkdtemp(join(tmpdir(), "drizzlepal-route-log-"));
    const previous = process.env.API_LOG_DIR;
    process.env.API_LOG_DIR = dir;
    try {
      const response = await apiGet(
        new NextRequest("http://localhost/api/session/unknown", {
          headers: { "x-trace-id": "trace-404" },
        }),
      );

      expect(response.status).toBe(404);
      const content = await readFile(join(dir, "api-route", "warn.log"), "utf8");
      const lines = content.trim().split("\n");
      expect(lines).toHaveLength(1);
      expect(JSON.parse(lines[0]!)).toMatchObject({
        scope: "api-route",
        traceId: "trace-404",
        status: 404,
      });
    } finally {
      if (previous === undefined) delete process.env.API_LOG_DIR;
      else process.env.API_LOG_DIR = previous;
      await rm(dir, { recursive: true, force: true });
    }
  });
});
