import { NextResponse } from "next/server";
import type { NextRequest } from "next/server";
import { randomUUID } from "node:crypto";

/**
 * Next.js 中间件：为所有进入应用的请求注入 X-Trace-Id 链路追踪头，
 * 确保浏览器端请求（附件下载、图片加载等）的 traceId 能按链路传递到后端，
 * 并在操作日志中完整记录。
 *
 * 逻辑：
 * 1. 如果请求头已携带 X-Trace-Id，保留原值；
 * 2. 否则生成新的 traceId，写入请求头并设置到浏览器 cookie，
 *    供后续请求（含 SSR 的 serverFetch）读取复用。
 */
export function middleware(request: NextRequest) {
  const incomingTraceId = request.headers.get("x-trace-id");
  const traceId = incomingTraceId ?? randomUUID();

  const requestHeaders = new Headers(request.headers);
  requestHeaders.set("x-trace-id", traceId);

  const response = NextResponse.next({
    request: {
      headers: requestHeaders,
    },
  });

  // 将 traceId 写入浏览器 cookie，后续请求（含 serverFetch SSR）可直接读取复用
  response.cookies.set("drizzlepal_trace_id", traceId, {
    path: "/",
    httpOnly: false,
    sameSite: "lax",
    maxAge: 60 * 60 * 24 * 30, // 30 天
  });

  return response;
}

export const config = {
  matcher: ["/((?!_next/static|_next/image|favicon.ico|.*\\.svg$).*)"],
};
