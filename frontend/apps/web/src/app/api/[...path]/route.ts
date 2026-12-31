import type { NextRequest } from "next/server";

import { AbstractRouteHandler } from "@/lib/server/http/abstract-route-handler";
import { dispatchApiRequest } from "@/lib/server/http/api-dispatch";
import type { RequestLogContext } from "@/lib/server/http/strategies/types";

class ApiRouteHandler extends AbstractRouteHandler {
  constructor() {
    super("api-route");
  }

  protected handleRequest(
    request: NextRequest,
    context: RequestLogContext,
  ): Promise<Response> {
    return dispatchApiRequest(request, context);
  }
}

const apiRouteHandler = new ApiRouteHandler();

export async function GET(request: NextRequest) {
  return apiRouteHandler.handle(request);
}

export async function POST(request: NextRequest) {
  return apiRouteHandler.handle(request);
}

export async function PUT(request: NextRequest) {
  return apiRouteHandler.handle(request);
}

export async function PATCH(request: NextRequest) {
  return apiRouteHandler.handle(request);
}

export async function DELETE(request: NextRequest) {
  return apiRouteHandler.handle(request);
}

export async function HEAD(request: NextRequest) {
  return apiRouteHandler.handle(request);
}

export async function OPTIONS(request: NextRequest) {
  return apiRouteHandler.handle(request);
}
