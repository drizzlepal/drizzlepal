import { NextRequest, NextResponse } from "next/server";
import type { AuthToken } from "@workspace/domains-auth/domain";
import { serverFetch } from "@/lib/server/fetch";
import {
  ACCESS_TOKEN_COOKIE,
  REFRESH_TOKEN_COOKIE,
  accessTokenCookieOptions,
  expiredCookieOptions,
  refreshTokenCookieOptions,
} from "@/lib/server/session";
import { getErrorMessage } from "@workspace/commons/errors";

export async function POST(request: NextRequest) {
  const refreshToken = request.cookies.get(REFRESH_TOKEN_COOKIE)?.value;
  if (!refreshToken) {
    return NextResponse.json({ message: "未找到刷新令牌" }, { status: 401 });
  }

  try {
    const token = await serverFetch<AuthToken>("/api/auth/refresh", {
      method: "POST",
      body: JSON.stringify({ refreshToken }),
      token: null,
      allowUnauthorized: true,
    });

    const response = NextResponse.json({ ok: true });
    response.cookies.set(ACCESS_TOKEN_COOKIE, token.accessToken, accessTokenCookieOptions);
    if (token.refreshToken) {
      response.cookies.set(REFRESH_TOKEN_COOKIE, token.refreshToken, refreshTokenCookieOptions);
    }
    return response;
  } catch (error) {
    const response = NextResponse.json(
      { message: getErrorMessage(error, "登录已过期") },
      { status: 401 },
    );
    response.cookies.set(ACCESS_TOKEN_COOKIE, "", expiredCookieOptions);
    response.cookies.set(REFRESH_TOKEN_COOKIE, "", expiredCookieOptions);
    return response;
  }
}
