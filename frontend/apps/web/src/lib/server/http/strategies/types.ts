// 统一 API 分发器与各策略之间共享的类型与常量。

import type { NextRequest } from "next/server";

export type HttpMethod =
  | "GET"
  | "POST"
  | "PUT"
  | "PATCH"
  | "DELETE"
  | "HEAD"
  | "OPTIONS";

export const ALL_HTTP_METHODS: HttpMethod[] = [
  "GET",
  "POST",
  "PUT",
  "PATCH",
  "DELETE",
  "HEAD",
  "OPTIONS",
];

export type RouteHandler = (request: NextRequest) => Promise<Response>;

/** 沿调用链传递的日志上下文：入口创建，策略回填 scope，最终由入口写一条日志。 */
export interface RequestLogContext {
  traceId: string;
  startedAt: number;
  scope: string;
  browserFingerprint: string;
}

/** 策略解析出的路由及其支持的 HTTP 方法。 */
export interface ResolvedRoute {
  methods: HttpMethod[];
}

export interface ApiStrategy {
  readonly scope: string;
  /**
   * 保留前缀：命中这些前缀但 resolve 返回 null 时视为 404，
   * 不再继续匹配后续策略（避免会话/BFF 等前缀被通用网关代理兜底）。
   */
  readonly reservedPrefixes?: string[];
  resolve(pathname: string): ResolvedRoute | null;
  /** 在入口传入的日志上下文下执行，不单独输出日志。 */
  handle(request: NextRequest, context: RequestLogContext): Promise<Response>;
}

/** 解码路径段；非法编码时保留原值，避免抛错变成 500。 */
export function decodePathSegment(value: string): string {
  try {
    return decodeURIComponent(value);
  } catch {
    return value;
  }
}

export function methodNotAllowedResponse(allowed: string[]): Response {
  return new Response(JSON.stringify({ message: "请求方法不支持" }), {
    status: 405,
    headers: {
      "Content-Type": "application/json",
      Allow: allowed.join(", "),
    },
  });
}

export function notFoundResponse(): Response {
  return new Response(JSON.stringify({ message: "接口不存在" }), {
    status: 404,
    headers: { "Content-Type": "application/json" },
  });
}
