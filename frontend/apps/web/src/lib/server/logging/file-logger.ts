// 日志写入器：请求日志按 scope 分目录、按级别分文件落盘，同时按级别输出到控制台。
// 写入失败时静默忽略，避免影响接口响应。

import { appendFile, mkdir } from "node:fs/promises";
import { dirname, join } from "node:path";

export type LogLevel = "info" | "warn" | "error";

export interface ApiLogEntry {
  time: string;
  level: LogLevel;
  scope: string;
  method: string;
  path: string;
  status: number;
  durationMs: number;
  traceId: string;
  error?: {
    name: string;
    message: string;
    stack?: string;
  };
}

/** 日志根目录：优先 `API_LOG_DIR`，默认 `<cwd>/logs`。 */
export function resolveLogDir(): string {
  const configured = process.env.API_LOG_DIR?.trim();
  return configured || join(process.cwd(), "logs");
}

function sanitizeScope(scope: string): string {
  const safe = scope.replace(/[^a-zA-Z0-9_-]/g, "_");
  return safe || "unknown";
}

// 同一文件的追加操作串行化，避免并发写入时行内容交错。
const pendingWrites = new Map<string, Promise<void>>();

export async function writeApiLog(entry: ApiLogEntry): Promise<void> {
  const filePath = join(resolveLogDir(), sanitizeScope(entry.scope), `${entry.level}.log`);
  const line = `${JSON.stringify(entry)}\n`;

  const previous = pendingWrites.get(filePath) ?? Promise.resolve();
  const current = previous.then(async () => {
    try {
      await mkdir(dirname(filePath), { recursive: true });
      await appendFile(filePath, line, "utf8");
    } catch {
      // 日志落盘失败不影响业务响应，也不输出到控制台
    }
  });

  pendingWrites.set(filePath, current);
  await current;
  if (pendingWrites.get(filePath) === current) {
    pendingWrites.delete(filePath);
  }
}

/**
 * 输出一条日志：同一行 JSON 同时打印到控制台并写入文件。
 * 控制台输出失败或文件写入失败都不影响调用方业务响应。
 */
export async function emitApiLog(entry: ApiLogEntry): Promise<void> {
  const line = JSON.stringify(entry);
  try {
    if (entry.level === "error") {
      console.error(line);
    } else if (entry.level === "warn") {
      console.warn(line);
    } else {
      console.info(line);
    }
  } catch {
    // 控制台输出失败不影响业务响应
  }
  await writeApiLog(entry);
}
