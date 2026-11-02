import { NextResponse } from "next/server";
import type { NextRequest } from "next/server";
import { randomUUID } from "node:crypto";

/**
 * Next.js 中间件：为所有进入应用的请求注入 X-Trace-Id 链路追踪头，
 * 确保浏览器端请求（附件下载、图片加载等）的 traceId 能按链路传递到后端，
 * 并在操作日志中完整记录。
 *
 * 链路：浏览器 → nginx → Next.js → 后端
 *
 * 逻辑：
 * 1. 如果请求头已携带 X-Trace-Id（浏览器生成），保留原值；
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

  // 将 traceId 写入响应头，供前端 JS 读取和后续请求复用
  response.headers.set("x-trace-id", traceId);

  // 将 traceId 写入浏览器 cookie，后续请求（含 SSR 的 serverFetch）可直接读取复用
  response.headers.append(
    "set-cookie",
    `drizzlepal_trace_id=${traceId}; Path=/; Max-Age=2592000; SameSite=Lax`
  );

  return response;
}

export const config = {
  matcher: ["/((?!_next/static|_next/image|favicon.ico|.*\\.svg$).*)"],
};
