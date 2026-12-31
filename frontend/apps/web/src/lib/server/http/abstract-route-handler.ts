// Route Handler 与各策略共用的抽象基类。
// `handle` 为模板方法：未传入日志上下文时创建上下文并在结束时落盘一条日志；
// 传入日志上下文（由统一入口经分发器传给策略）时共享上下文执行且不重复写日志。

import { randomUUID } from "node:crypto";
import type { NextRequest } from "next/server";

import { emitApiLog, type ApiLogEntry, type LogLevel } from "../logging/file-logger";
import type { RequestLogContext } from "./strategies/types";

function resolveTraceId(request: NextRequest): string {
  return (
    request.headers?.get("x-trace-id") ||
    request.cookies?.get("drizzlepal_trace_id")?.value ||
    randomUUID()
  );
}

function levelForStatus(status: number): LogLevel {
  if (status >= 500) return "error";
  if (status >= 400) return "warn";
  return "info";
}

function serializeError(error: unknown): NonNullable<ApiLogEntry["error"]> {
  if (error instanceof Error) {
    return { name: error.name, message: error.message, stack: error.stack };
  }
  return { name: "Error", message: String(error) };
}

export abstract class AbstractRouteHandler {
  constructor(public readonly scope: string) {}

  public async handle(
    request: NextRequest,
    logContext?: RequestLogContext,
  ): Promise<Response> {
    if (logContext) {
      return this.handleRequest(request, logContext);
    }

    const context: RequestLogContext = {
      traceId: resolveTraceId(request),
      startedAt: performance.now(),
      scope: this.scope,
    };

    try {
      const response = await this.handleRequest(request, context);
      await this.writeRequestLog(request, response.status, context);
      return response;
    } catch (error) {
      await this.writeRequestLog(request, 500, context, error);
      return Response.json(
        { message: "服务器内部错误" },
        {
          status: 500,
          headers: { "x-trace-id": context.traceId },
        },
      );
    }
  }

  protected abstract handleRequest(
    request: NextRequest,
    context: RequestLogContext,
  ): Promise<Response>;

  private async writeRequestLog(
    request: NextRequest,
    status: number,
    context: RequestLogContext,
    error?: unknown,
  ): Promise<void> {
    const url = new URL(request.url);
    const entry: ApiLogEntry = {
      time: new Date().toISOString(),
      level: error !== undefined ? "error" : levelForStatus(status),
      scope: context.scope,
      method: request.method.toUpperCase(),
      path: `${url.pathname}${url.search}`,
      status,
      durationMs: Math.round((performance.now() - context.startedAt) * 100) / 100,
      traceId: context.traceId,
    };
    if (error !== undefined) {
      entry.error = serializeError(error);
    }
    await emitApiLog(entry);
  }
}
