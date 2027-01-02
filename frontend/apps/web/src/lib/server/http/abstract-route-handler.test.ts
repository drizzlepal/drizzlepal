import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { access, mkdtemp, readFile, rm } from "node:fs/promises";
import { tmpdir } from "node:os";
import { join } from "node:path";
import { NextRequest } from "next/server";

import { AbstractRouteHandler } from "@/lib/server/http/abstract-route-handler";
import { SESSION_REFRESHED_HEADER } from "@/lib/client/session-events";
import { markSessionRefreshed } from "@/lib/server/session/refresh-context";
import type { RequestLogContext } from "@/lib/server/http/strategies/types";

class TestHandler extends AbstractRouteHandler {
  constructor(
    private readonly respond: (request: NextRequest) => Response | Promise<Response>,
    scope = "test-scope",
  ) {
    super(scope);
  }

  protected handleRequest(
    request: NextRequest,
    _context: RequestLogContext,
  ): Promise<Response> {
    return Promise.resolve(this.respond(request));
  }
}

class EntryHandler extends AbstractRouteHandler {
  constructor(private readonly child: AbstractRouteHandler) {
    super("api-route");
  }

  protected handleRequest(
    request: NextRequest,
    context: RequestLogContext,
  ): Promise<Response> {
    context.scope = this.child.scope;
    return this.child.handle(request, context);
  }
}

async function readLogEntries(dir: string, scope: string, level: string) {
  const content = await readFile(join(dir, scope, `${level}.log`), "utf8");
  return content
    .trim()
    .split("\n")
    .map((line) => JSON.parse(line));
}

describe("AbstractRouteHandler", () => {
  let dir: string;
  let originalLogDir: string | undefined;

  beforeEach(async () => {
    originalLogDir = process.env.API_LOG_DIR;
    dir = await mkdtemp(join(tmpdir(), "drizzlepal-abstract-route-"));
    process.env.API_LOG_DIR = dir;
  });

  afterEach(async () => {
    vi.restoreAllMocks();
    if (originalLogDir === undefined) {
      delete process.env.API_LOG_DIR;
    } else {
      process.env.API_LOG_DIR = originalLogDir;
    }
    await rm(dir, { recursive: true, force: true });
  });

  it("writes one info log to file and console with request fields", async () => {
    const consoleSpies = [
      vi.spyOn(console, "log").mockImplementation(() => {}),
      vi.spyOn(console, "info").mockImplementation(() => {}),
      vi.spyOn(console, "warn").mockImplementation(() => {}),
      vi.spyOn(console, "error").mockImplementation(() => {}),
    ];
    const [logSpy, infoSpy, warnSpy, errorSpy] = consoleSpies;
    const handler = new TestHandler(() => new Response("ok", { status: 200 }));

    const response = await handler.handle(
      new NextRequest("http://localhost/api/demo?x=1", {
        headers: { "x-trace-id": "trace-header" },
      }),
    );

    expect(response.status).toBe(200);
    await expect(access(join(dir, "test-scope", "warn.log"))).rejects.toThrow();
    await expect(access(join(dir, "test-scope", "error.log"))).rejects.toThrow();
    const entries = await readLogEntries(dir, "test-scope", "info");
    expect(entries).toHaveLength(1);
    expect(entries[0]).toMatchObject({
      level: "info",
      scope: "test-scope",
      method: "GET",
      path: "/api/demo?x=1",
      status: 200,
      traceId: "trace-header",
      clientIp: "-",
    });
    expect(typeof entries[0].time).toBe("string");
    expect(typeof entries[0].durationMs).toBe("number");

    expect(infoSpy).toHaveBeenCalledTimes(1);
    expect(JSON.parse(infoSpy!.mock.calls[0]![0] as string)).toEqual(entries[0]);
    expect(logSpy).not.toHaveBeenCalled();
    expect(warnSpy).not.toHaveBeenCalled();
    expect(errorSpy).not.toHaveBeenCalled();
  });

  it("routes 4xx to warn.log/warn console and 5xx to error.log/error console", async () => {
    const warnSpy = vi.spyOn(console, "warn").mockImplementation(() => {});
    const errorSpy = vi.spyOn(console, "error").mockImplementation(() => {});
    const infoSpy = vi.spyOn(console, "info").mockImplementation(() => {});
    const warnHandler = new TestHandler(() => new Response("missing", { status: 404 }));
    const errorHandler = new TestHandler(() => new Response("failed", { status: 502 }));

    await warnHandler.handle(new NextRequest("http://localhost/api/warn"));
    await errorHandler.handle(new NextRequest("http://localhost/api/error"));

    const warnEntries = await readLogEntries(dir, "test-scope", "warn");
    const errorEntries = await readLogEntries(dir, "test-scope", "error");
    expect(warnEntries[0]).toMatchObject({ level: "warn", status: 404 });
    expect(errorEntries[0]).toMatchObject({ level: "error", status: 502 });
    expect(warnSpy).toHaveBeenCalledTimes(1);
    expect(JSON.parse(warnSpy.mock.calls[0]![0] as string)).toEqual(warnEntries[0]);
    expect(errorSpy).toHaveBeenCalledTimes(1);
    expect(JSON.parse(errorSpy.mock.calls[0]![0] as string)).toEqual(errorEntries[0]);
    expect(infoSpy).not.toHaveBeenCalled();
  });

  it("catches unhandled errors, logs stack and returns 500 JSON", async () => {
    const errorSpy = vi.spyOn(console, "error").mockImplementation(() => {});
    const handler = new TestHandler(() => {
      throw new Error("boom");
    });

    const response = await handler.handle(
      new NextRequest("http://localhost/api/error", {
        headers: { cookie: "drizzlepal_trace_id=trace-cookie" },
      }),
    );

    expect(response.status).toBe(500);
    expect(response.headers.get("x-trace-id")).toBe("trace-cookie");
    await expect(response.json()).resolves.toEqual({ message: "服务器内部错误" });
    const entries = await readLogEntries(dir, "test-scope", "error");
    expect(entries).toHaveLength(1);
    expect(entries[0]).toMatchObject({
      level: "error",
      status: 500,
      traceId: "trace-cookie",
      clientIp: "-",
      error: { name: "Error", message: "boom" },
    });
    expect(entries[0].error.stack).toContain("boom");
    expect(errorSpy).toHaveBeenCalledTimes(1);
    expect(JSON.parse(errorSpy.mock.calls[0]![0] as string)).toEqual(entries[0]);
  });

  it("resolves traceId from header, then cookie, then generated UUID", async () => {
    const handler = new TestHandler(() => new Response("ok"));

    await handler.handle(
      new NextRequest("http://localhost/api/trace", {
        headers: {
          "x-trace-id": "header-trace",
          cookie: "drizzlepal_trace_id=cookie-trace",
        },
      }),
    );
    await handler.handle(
      new NextRequest("http://localhost/api/trace", {
        headers: { cookie: "drizzlepal_trace_id=cookie-trace" },
      }),
    );
    await handler.handle(new NextRequest("http://localhost/api/trace"));

    const entries = await readLogEntries(dir, "test-scope", "info");
    expect(entries.map((entry) => entry.traceId)).toEqual([
      "header-trace",
      "cookie-trace",
      expect.stringMatching(
        /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i,
      ),
    ]);
  });

  it("resolves clientIp from x-forwarded-for first hop, x-real-ip, cookie, then dash", async () => {
    const handler = new TestHandler(() => new Response("ok"));

    await handler.handle(
      new NextRequest("http://localhost/api/ip", {
        headers: {
          "x-forwarded-for": "203.0.113.5, 10.0.0.1",
          "x-real-ip": "198.51.100.7",
          cookie: "drizzlepal_client_ip=192.0.2.9",
        },
      }),
    );
    await handler.handle(
      new NextRequest("http://localhost/api/ip", {
        headers: {
          "x-real-ip": "198.51.100.7",
          cookie: "drizzlepal_client_ip=192.0.2.9",
        },
      }),
    );
    await handler.handle(
      new NextRequest("http://localhost/api/ip", {
        headers: { cookie: "drizzlepal_client_ip=192.0.2.9%20" },
      }),
    );
    await handler.handle(new NextRequest("http://localhost/api/ip"));

    const entries = await readLogEntries(dir, "test-scope", "info");
    expect(entries.map((entry) => entry.clientIp)).toEqual([
      "203.0.113.5",
      "198.51.100.7",
      "192.0.2.9",
      "-",
    ]);
  });

  it("marks the response when session tokens were refreshed during the request", async () => {
    const handler = new TestHandler(() => {
      markSessionRefreshed();
      return new Response("ok");
    });

    const marked = await handler.handle(new NextRequest("http://localhost/api/refreshed"));
    const plain = await new TestHandler(() => new Response("ok")).handle(
      new NextRequest("http://localhost/api/plain"),
    );

    expect(marked.headers.get(SESSION_REFRESHED_HEADER)).toBe("1");
    expect(plain.headers.get(SESSION_REFRESHED_HEADER)).toBeNull();
  });

  it("logs once total when a child handler shares the parent log context", async () => {
    const child = new TestHandler(() => new Response("child", { status: 201 }), "session");
    const entry = new EntryHandler(child);

    const response = await entry.handle(
      new NextRequest("http://localhost/api/session/info", {
        headers: { "x-trace-id": "shared-trace" },
      }),
    );

    expect(response.status).toBe(201);
    const childEntries = await readLogEntries(dir, "session", "info");
    expect(childEntries).toHaveLength(1);
    expect(childEntries[0]).toMatchObject({
      scope: "session",
      traceId: "shared-trace",
      status: 201,
    });
    await expect(access(join(dir, "api-route"))).rejects.toThrow();
  });
});
