import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { mkdtemp, readFile, rm, writeFile } from "node:fs/promises";
import { tmpdir } from "node:os";
import { join } from "node:path";

import {
  emitApiLog,
  resolveLogDir,
  writeApiLog,
  type ApiLogEntry,
} from "@/lib/server/logging/file-logger";

function makeEntry(overrides: Partial<ApiLogEntry> = {}): ApiLogEntry {
  return {
    time: "2026-12-31T00:00:00.000Z",
    level: "info",
    scope: "session",
    method: "GET",
    path: "/api/session/info",
    status: 200,
    durationMs: 1.5,
    traceId: "trace-1",
    clientIp: "127.0.0.1",
    browserFingerprint: "-",
    userAgent: "node",
    referer: "-",
    host: "localhost",
    cookieKeys: "-",
    ...overrides,
  };
}

async function readLogEntries(dir: string, scope: string, level: string) {
  const content = await readFile(join(dir, scope, `${level}.log`), "utf8");
  return content
    .trim()
    .split("\n")
    .map((line) => JSON.parse(line));
}

describe("file logger", () => {
  let dir: string;
  let originalLogDir: string | undefined;

  beforeEach(async () => {
    originalLogDir = process.env.API_LOG_DIR;
    dir = await mkdtemp(join(tmpdir(), "drizzlepal-file-logger-"));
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

  it("writes JSON lines to <logDir>/<scope>/<level>.log", async () => {
    expect(resolveLogDir()).toBe(dir);

    await writeApiLog(makeEntry());
    await writeApiLog(
      makeEntry({ scope: "bff", level: "error", status: 500, traceId: "trace-2" }),
    );

    const infoContent = await readFile(join(dir, "session", "info.log"), "utf8");
    const errorContent = await readFile(join(dir, "bff", "error.log"), "utf8");
    expect(infoContent.trim().split("\n")).toHaveLength(1);
    expect(JSON.parse(infoContent)).toMatchObject({
      scope: "session",
      level: "info",
      traceId: "trace-1",
    });
    expect(JSON.parse(errorContent)).toMatchObject({
      scope: "bff",
      level: "error",
      traceId: "trace-2",
    });
  });

  it("serializes concurrent writes to the same file without losing lines", async () => {
    await Promise.all(
      Array.from({ length: 20 }, (_, index) =>
        writeApiLog(makeEntry({ traceId: `trace-${index}` })),
      ),
    );

    const content = await readFile(join(dir, "session", "info.log"), "utf8");
    const lines = content.trim().split("\n");
    expect(lines).toHaveLength(20);
    const traceIds = lines.map((line) => JSON.parse(line).traceId).sort();
    expect(traceIds).toEqual(
      Array.from({ length: 20 }, (_, index) => `trace-${index}`).sort(),
    );
  });

  it("does not throw when the log directory cannot be written", async () => {
    const blocker = join(dir, "not-a-directory");
    await writeFile(blocker, "x", "utf8");
    process.env.API_LOG_DIR = join(blocker, "nested");

    await expect(writeApiLog(makeEntry())).resolves.toBeUndefined();
  });

  it("emitApiLog prints the same JSON line to the matching console method and file", async () => {
    const infoSpy = vi.spyOn(console, "info").mockImplementation(() => {});
    const warnSpy = vi.spyOn(console, "warn").mockImplementation(() => {});
    const errorSpy = vi.spyOn(console, "error").mockImplementation(() => {});

    await emitApiLog(makeEntry({ level: "info", traceId: "t-info" }));
    await emitApiLog(makeEntry({ level: "warn", traceId: "t-warn", status: 400 }));
    await emitApiLog(makeEntry({ level: "error", traceId: "t-error", status: 500 }));

    expect(infoSpy).toHaveBeenCalledTimes(1);
    expect(warnSpy).toHaveBeenCalledTimes(1);
    expect(errorSpy).toHaveBeenCalledTimes(1);

    const consoleInfo = JSON.parse(infoSpy.mock.calls[0]![0] as string);
    const fileInfo = (await readLogEntries(dir, "session", "info"))[0];
    expect(consoleInfo).toEqual(fileInfo);

    const consoleWarn = JSON.parse(warnSpy.mock.calls[0]![0] as string);
    const fileWarn = (await readLogEntries(dir, "session", "warn"))[0];
    expect(consoleWarn).toEqual(fileWarn);

    const consoleError = JSON.parse(errorSpy.mock.calls[0]![0] as string);
    const fileError = (await readLogEntries(dir, "session", "error"))[0];
    expect(consoleError).toEqual(fileError);
  });

  it("does not throw when console output fails", async () => {
    vi.spyOn(console, "info").mockImplementation(() => {
      throw new Error("console failed");
    });

    await expect(emitApiLog(makeEntry())).resolves.toBeUndefined();
    const entries = await readLogEntries(dir, "session", "info");
    expect(entries).toHaveLength(1);
  });

  it("falls back to process.cwd()/logs when API_LOG_DIR is unset", () => {
    delete process.env.API_LOG_DIR;
    expect(resolveLogDir()).toBe(join(process.cwd(), "logs"));
  });
});
