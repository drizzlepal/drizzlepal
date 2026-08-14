import { NextRequest, NextResponse } from "next/server";
import type { AuthToken } from "@workspace/domains-auth/domain";
import { serverFetch } from "@/lib/server/fetch";
import {
  ACCESS_TOKEN_COOKIE,
  REFRESH_TOKEN_COOKIE,
  accessTokenCookieOptions,
  refreshTokenCookieOptions,
} from "@/lib/server/session";
import { getErrorMessage } from "@workspace/commons/errors";

export async function POST(request: NextRequest) {
  const body = (await request.json().catch(() => null)) as {
    identifier?: string;
    password?: string;
    deviceType?: string;
    deviceId?: string;
  } | null;
  const identifier = body?.identifier ?? "";
  const password = body?.password ?? "";

  try {
    const token = await serverFetch<AuthToken>("/api/auth/login", {
      method: "POST",
      body: JSON.stringify({
        identifier,
        password,
        deviceType: body?.deviceType || "WEB",
        deviceId: body?.deviceId || undefined,
      }),
      token: null,
      allowUnauthorized: true,
    });

    const response = NextResponse.json({
      userId: token.userId,
      sessionId: token.sessionId,
      username: identifier,
    });
    response.cookies.set(ACCESS_TOKEN_COOKIE, token.accessToken, accessTokenCookieOptions);
    if (token.refreshToken) {
      response.cookies.set(REFRESH_TOKEN_COOKIE, token.refreshToken, refreshTokenCookieOptions);
    }
    return response;
  } catch (error) {
    return NextResponse.json(
      { message: getErrorMessage(error, "用户名或密码错误") },
      { status: 401 },
    );
  }
}
