// 通用网关代理策略：兜底转发 /api/* 到后端 9005。

import type { NextRequest } from "next/server";

import { proxyBackendRequest } from "@/lib/server/http/backend-proxy";

import { AbstractRouteHandler } from "../abstract-route-handler";
import {
  ALL_HTTP_METHODS,
  type ApiStrategy,
  type RequestLogContext,
} from "./types";

export class GatewayProxyStrategy extends AbstractRouteHandler implements ApiStrategy {
  constructor() {
    super("gateway-proxy");
  }

  resolve(pathname: string) {
    const isApiPath = pathname === "/api" || pathname.startsWith("/api/");
    return isApiPath ? { methods: ALL_HTTP_METHODS } : null;
  }

  protected handleRequest(
    request: NextRequest,
    context: RequestLogContext,
  ): Promise<Response> {
    context.scope = this.scope;
    return proxyBackendRequest(request);
  }
}

export const gatewayProxyStrategy = new GatewayProxyStrategy();
