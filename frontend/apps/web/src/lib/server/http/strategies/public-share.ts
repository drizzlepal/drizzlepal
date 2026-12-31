// 公开分享策略：/api/public/share/[token] GET 转发到后端公开分享接口。

import type { NextRequest } from "next/server";

import { proxyBackendRequest } from "@/lib/server/http/backend-proxy";

import { AbstractRouteHandler } from "../abstract-route-handler";
import {
  decodePathSegment,
  methodNotAllowedResponse,
  notFoundResponse,
  type ApiStrategy,
  type RequestLogContext,
} from "./types";

const SHARE_PATH = /^\/api\/public\/share\/([^/]+)$/;

function parseShareToken(pathname: string): string | null {
  const match = SHARE_PATH.exec(pathname);
  if (!match) return null;
  const rawToken = match[1];
  if (!rawToken) return null;
  return decodePathSegment(rawToken);
}

export class PublicShareStrategy extends AbstractRouteHandler implements ApiStrategy {
  readonly reservedPrefixes = ["/api/public/share"];

  constructor() {
    super("public-share");
  }

  resolve(pathname: string) {
    return parseShareToken(pathname) !== null ? { methods: ["GET" as const] } : null;
  }

  protected async handleRequest(
    request: NextRequest,
    context: RequestLogContext,
  ): Promise<Response> {
    context.scope = this.scope;
    const pathname = new URL(request.url).pathname;
    const token = parseShareToken(pathname);
    if (!token) return notFoundResponse();
    if (request.method.toUpperCase() !== "GET") return methodNotAllowedResponse(["GET"]);
    return proxyBackendRequest(request, `/api/public/share/${encodeURIComponent(token)}`);
  }
}

export const publicShareStrategy = new PublicShareStrategy();
