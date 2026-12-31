// BFF 策略：浏览器业务 API RPC（/api/bff/[scope]/[method]）。

import { NextResponse, type NextRequest } from "next/server";

import { parseRpcRequest } from "@/lib/utils/rpc-codec";
import { invokeServerApi } from "@/lib/server/api/api-actions";
import type { ApiActionResult } from "@/lib/server/api/api-action-types";

import { AbstractRouteHandler } from "../abstract-route-handler";
import {
  decodePathSegment,
  methodNotAllowedResponse,
  notFoundResponse,
  type ApiStrategy,
  type RequestLogContext,
} from "./types";

const BFF_PATH = /^\/api\/bff\/([^/]+)\/([^/]+)$/;

function parseBffPath(pathname: string): { scope: string; method: string } | null {
  const match = BFF_PATH.exec(pathname);
  if (!match) return null;
  const rawScope = match[1];
  const rawMethod = match[2];
  if (!rawScope || !rawMethod) return null;
  return {
    scope: decodePathSegment(rawScope),
    method: decodePathSegment(rawMethod),
  };
}

async function handleBff(
  request: NextRequest,
  scope: string,
  method: string,
): Promise<Response> {
  let args: unknown[];
  try {
    args = await parseRpcRequest(request);
  } catch (error) {
    const result: ApiActionResult = {
      ok: false,
      error: {
        name: "ApiError",
        message: error instanceof Error ? error.message : "无效的请求参数",
        status: 400,
      },
    };
    return NextResponse.json(result, { status: 400 });
  }

  const result = await invokeServerApi(scope, method, args);
  return NextResponse.json(result);
}

export class BffStrategy extends AbstractRouteHandler implements ApiStrategy {
  readonly reservedPrefixes = ["/api/bff"];

  constructor() {
    super("bff");
  }

  resolve(pathname: string) {
    return parseBffPath(pathname) ? { methods: ["POST" as const] } : null;
  }

  protected async handleRequest(
    request: NextRequest,
    context: RequestLogContext,
  ): Promise<Response> {
    context.scope = this.scope;
    const pathname = new URL(request.url).pathname;
    const parsed = parseBffPath(pathname);
    if (!parsed) return notFoundResponse();
    if (request.method.toUpperCase() !== "POST") return methodNotAllowedResponse(["POST"]);
    return handleBff(request, parsed.scope, parsed.method);
  }
}

export const bffStrategy = new BffStrategy();
