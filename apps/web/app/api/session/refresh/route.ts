import { NextRequest, NextResponse } from "next/server";
import type { AuthToken } from "@/lib/models";
import { serverFetch } from "@/lib/server/fetch";
import {
  ACCESS_TOKEN_COOKIE,
  REFRESH_TOKEN_COOKIE,
  accessTokenCookieOptions,
  expiredCookieOptions,
  refreshTokenCookieOptions,
} from "@/lib/server/session";
import { getErrorMessage } from "@/lib/errors";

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
