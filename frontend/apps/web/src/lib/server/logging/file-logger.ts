// 日志写入器：请求日志按 scope 分目录、按级别分文件落盘，同时按级别输出到控制台。
// 写入失败时静默忽略，避免影响接口响应。
// 新增：单个日志文件超过阈值时自动 gzip 压缩归档；模块加载时自动删除超过保留期的日志。

import { appendFile, mkdir, readdir, stat, unlink } from "node:fs/promises";
import { createReadStream, createWriteStream } from "node:fs";
import { createGzip } from "node:zlib";
import { pipeline } from "node:stream/promises";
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
  clientIp: string;
  browserFingerprint: string;
  userAgent: string;
  referer: string;
  host: string;
  cookieKeys: string;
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

/** 日志轮转阈值（字节），单个日志文件超过后自动 gzip 压缩归档。可通过环境变量 `LOG_ROTATE_SIZE_BYTES` 覆盖。 */
export const LOG_ROTATE_SIZE_BYTES = Number(process.env.LOG_ROTATE_SIZE_BYTES ?? 10 * 1024 * 1024);

/** 日志保留天数，超过期限的日志文件会被删除。可通过环境变量 `LOG_RETENTION_DAYS` 覆盖。 */
export const LOG_RETENTION_DAYS = Number(process.env.LOG_RETENTION_DAYS ?? 7);

function sanitizeScope(scope: string): string {
  const safe = scope.replace(/[^a-zA-Z0-9_-]/g, "_");
  return safe || "unknown";
}

// 同一文件的追加操作串行化，避免并发写入时行内容交错。
const pendingWrites = new Map<string, Promise<void>>();

/** 检查目标日志文件是否超过轮转阈值，超过则先 gzip 压缩归档为 `<file>.<ts>.log.gz`，再新建空文件。 */
async function rotateLogIfNeeded(filePath: string): Promise<void> {
  try {
    const fileStat = await stat(filePath);
    if (fileStat.size < LOG_ROTATE_SIZE_BYTES) {
      return;
    }
    const timestamp = Date.now();
    const gzPath = `${filePath}.${timestamp}.log.gz`;
    await pipeline(createReadStream(filePath), createGzip(), createWriteStream(gzPath));
    await unlink(filePath);
  } catch {
    // 轮转失败不影响业务响应，继续尝试直接追加写入
  }
}

export async function writeApiLog(entry: ApiLogEntry): Promise<void> {
  const filePath = join(resolveLogDir(), sanitizeScope(entry.scope), `${entry.level}.log`);
  const line = `${JSON.stringify(entry)}\n`;

  await rotateLogIfNeeded(filePath);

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

/** 递归扫描日志根目录，删除 mtime 超过保留期限的 `.log` 和 `*.log.*.gz` 文件。 */
async function cleanupExpiredLogs(): Promise<void> {
  try {
    const logDir = resolveLogDir();
    const cutoff = Date.now() - LOG_RETENTION_DAYS * 24 * 60 * 60 * 1000;

    async function walk(dir: string): Promise<void> {
      const entries = await readdir(dir, { withFileTypes: true });
      for (const entry of entries) {
        const fullPath = join(dir, entry.name);
        if (entry.isDirectory()) {
          await walk(fullPath);
        } else if (entry.isFile()) {
          const name = entry.name;
          const isLogFile = name.endsWith(".log") || (name.endsWith(".gz") && name.includes(".log."));
          if (isLogFile) {
            try {
              const st = await stat(fullPath);
              if (st.mtimeMs < cutoff) {
                await unlink(fullPath);
              }
            } catch {
              // 单个文件删除失败不影响其他文件
            }
          }
        }
      }
    }

    await walk(logDir);
  } catch {
    // 清理失败不影响业务响应
  }
}

// 模块加载时自动执行一次过期清理（fire-and-forget，失败不影响任何事情）。
cleanupExpiredLogs();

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
