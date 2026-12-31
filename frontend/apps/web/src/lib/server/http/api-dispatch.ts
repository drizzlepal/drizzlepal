// 统一 API 分发器：所有 /api/* 请求进入唯一 Route Handler 后，
// 按策略顺序匹配并分发给会话、BFF、公开分享或通用网关代理策略。

import type { NextRequest } from "next/server";

import { bffStrategy } from "./strategies/bff";
import { gatewayProxyStrategy } from "./strategies/gateway-proxy";
import { publicShareStrategy } from "./strategies/public-share";
import { sessionStrategy } from "./strategies/session";
import {
  methodNotAllowedResponse,
  notFoundResponse,
  type ApiStrategy,
  type HttpMethod,
  type RequestLogContext,
} from "./strategies/types";

const STRATEGIES: ApiStrategy[] = [
  sessionStrategy,
  bffStrategy,
  publicShareStrategy,
  gatewayProxyStrategy,
];

function matchesReservedPrefix(pathname: string, prefixes: readonly string[] | undefined): boolean {
  if (!prefixes) return false;
  return prefixes.some((prefix) => pathname === prefix || pathname.startsWith(`${prefix}/`));
}

export async function dispatchApiRequest(
  request: NextRequest,
  context: RequestLogContext,
): Promise<Response> {
  const pathname = new URL(request.url).pathname;
  const method = request.method.toUpperCase() as HttpMethod;

  for (const strategy of STRATEGIES) {
    const resolved = strategy.resolve(pathname);
    if (resolved) {
      if (!resolved.methods.includes(method)) {
        return methodNotAllowedResponse(resolved.methods);
      }
      context.scope = strategy.scope;
      return strategy.handle(request, context);
    }
    if (matchesReservedPrefix(pathname, strategy.reservedPrefixes)) {
      return notFoundResponse();
    }
  }

  return notFoundResponse();
}
