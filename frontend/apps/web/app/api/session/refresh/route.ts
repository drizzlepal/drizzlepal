import { NextRequest, NextResponse } from "next/server";
import { createBackendSessionApi } from "@workspace/domains-auth/infrastructure";
import { serverFetch } from "@/lib/server/fetch";
import {
  ACCESS_TOKEN_COOKIE,
  REFRESH_TOKEN_COOKIE,
  accessTokenCookieOptions,
  cookieMaxAgeFrom,
  expiredCookieOptions,
  refreshTokenCookieOptions,
} from "@/lib/server/session";
import { setAppearanceCookie, syncAppearanceCookie } from "@/lib/server/appearance-session";
import { getErrorMessage } from "@workspace/commons/errors";

const backendSessionApi = createBackendSessionApi(serverFetch);

export async function POST(request: NextRequest) {
  const refreshToken = request.cookies.get(REFRESH_TOKEN_COOKIE)?.value;
  if (!refreshToken) {
    return NextResponse.json({ message: "未找到刷新令牌" }, { status: 401 });
  }

  try {
    const token = await backendSessionApi.refresh(refreshToken);

    const response = NextResponse.json({ ok: true, accessToken: token.accessToken });
    response.cookies.set(ACCESS_TOKEN_COOKIE, token.accessToken, {
      ...accessTokenCookieOptions,
      maxAge: cookieMaxAgeFrom(token.accessTokenExpiresAt),
    });
    if (token.refreshToken) {
      response.cookies.set(REFRESH_TOKEN_COOKIE, token.refreshToken, {
        ...refreshTokenCookieOptions,
        maxAge: cookieMaxAgeFrom(token.refreshTokenExpiresAt),
      });
    }
    await syncAppearanceCookie(response, token.accessToken);
    return response;
  } catch (error) {
    const response = NextResponse.json(
      { message: getErrorMessage(error, "登录已过期") },
      { status: 401 },
    );
    response.cookies.set(ACCESS_TOKEN_COOKIE, "", expiredCookieOptions);
    response.cookies.set(REFRESH_TOKEN_COOKIE, "", expiredCookieOptions);
    setAppearanceCookie(response, null);
    return response;
  }
}
