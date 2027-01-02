// Route Handler 与各策略共用的抽象基类。
// `handle` 为模板方法：未传入日志上下文时创建上下文并在结束时落盘一条日志；
// 传入日志上下文（由统一入口经分发器传给策略）时共享上下文执行且不重复写日志。

import { NextResponse, type NextRequest } from "next/server";

import { emitApiLog, type ApiLogEntry, type LogLevel } from "../logging/file-logger";
import { SESSION_REFRESHED_HEADER } from "../../client/session-events";
import { runWithSessionRefreshState } from "../session/refresh-context";
import type { RequestLogContext } from "./strategies/types";

function resolveTraceId(request: NextRequest): string {
  return (
    request.headers?.get("x-trace-id") ||
    request.cookies?.get("drizzlepal_trace_id")?.value ||
    crypto.randomUUID()
  );
}

function resolveClientIp(request: NextRequest): string {
  const forwardedFor = request.headers?.get("x-forwarded-for");
  const firstHop = forwardedFor?.split(",")[0]?.trim();
  if (firstHop) return firstHop;

  const realIp = request.headers?.get("x-real-ip")?.trim();
  if (realIp) return realIp;

  const cookieIp = request.cookies?.get("drizzlepal_client_ip")?.value;
  if (cookieIp) {
    try {
      const decoded = decodeURIComponent(cookieIp).trim();
      if (decoded) return decoded;
    } catch {
      const fallback = cookieIp.trim();
      if (fallback) return fallback;
    }
  }
  return "-";
}

function levelForStatus(status: number): LogLevel {
  if (status >= 500) return "error";
  if (status >= 400) return "warn";
  return "info";
}

function resolveUserAgent(request: NextRequest): string {
  return request.headers?.get("user-agent") ?? "-";
}

function resolveReferer(request: NextRequest): string {
  return request.headers?.get("referer") ?? "-";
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

    // 指纹来源：SSR 回环调用时在 x-device-fingerprint 头（api-client.ts 从 RSC 上下文
    // 读取后转发）；浏览器直连时在 Cookie。两者都取不到才生成新指纹并写 Set-Cookie。
    const headerFp = request.headers?.get("x-device-fingerprint")?.trim();
    const cookieFp = request.cookies?.get("drizzlepal_device_fingerprint")?.value;
    const existingFp = headerFp || cookieFp || "";
    const browserFingerprint = existingFp || crypto.randomUUID();
    // 只有浏览器直连（走 Cookie）才需要补写 Set-Cookie；SSR 回环请求写 Cookie 无意义。
    const isNewFp = !existingFp && !headerFp;

    const context: RequestLogContext = {
      traceId: resolveTraceId(request),
      startedAt: performance.now(),
      scope: this.scope,
      browserFingerprint,
    };

    const refreshState = { refreshed: false };

    try {
      const response = await runWithSessionRefreshState(refreshState, () =>
        this.handleRequest(request, context),
      );

      // 本次请求在服务端发生过令牌续期时标记响应，浏览器端据此立即刷新菜单
      if (refreshState.refreshed) {
        try {
          response.headers.set(SESSION_REFRESHED_HEADER, "1");
        } catch {
          // 不可变响应头时忽略标记，不影响主流程
        }
      }

      // 首次访问（无浏览器指纹 Cookie）时，在响应中写入 Set-Cookie，
      // 确保后续请求都能透传指纹到后端日志链路。
      if (isNewFp) {
        if (response instanceof NextResponse) {
          response.cookies.set("drizzlepal_device_fingerprint", browserFingerprint, {
            path: "/",
            maxAge: 31536000, // 365 天
            sameSite: "lax",
          });
        } else {
          response.headers.append(
            "set-cookie",
            `drizzlepal_device_fingerprint=${encodeURIComponent(browserFingerprint)}; Path=/; Max-Age=31536000; SameSite=Lax`,
          );
        }
      }

      await this.writeRequestLog(request, response.status, context);
      return response;
    } catch (error) {
      const errorResponse = Response.json(
        { message: "服务器内部错误" },
        {
          status: 500,
          headers: { "x-trace-id": context.traceId },
        },
      );
      if (isNewFp) {
        errorResponse.headers.append(
          "set-cookie",
          `drizzlepal_device_fingerprint=${encodeURIComponent(browserFingerprint)}; Path=/; Max-Age=31536000; SameSite=Lax`,
        );
      }
      await this.writeRequestLog(request, 500, context, error);
      return errorResponse;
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
      clientIp: resolveClientIp(request),
      browserFingerprint: context.browserFingerprint,
      userAgent: resolveUserAgent(request),
      referer: resolveReferer(request),
      // 诊断字段：触发该请求的 host（SSR 回环会绕公网）与回环请求携带的 Cookie 名
      host: request.headers?.get("host") ?? "-",
      cookieKeys: request.cookies
        ? Array.from(request.cookies.getAll()).map((c) => c.name).join(",")
        : "-",
    };
    if (error !== undefined) {
      entry.error = serializeError(error);
    }
    await emitApiLog(entry);
  }
}
