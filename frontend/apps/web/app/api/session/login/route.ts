import { NextRequest, NextResponse } from "next/server";
import { createBackendSessionApi } from "@workspace/domains-auth/infrastructure";
import { serverFetch } from "@/lib/server/fetch";
import {
  ACCESS_TOKEN_COOKIE,
  REFRESH_TOKEN_COOKIE,
  accessTokenCookieOptions,
  cookieMaxAgeFrom,
  refreshTokenCookieOptions,
} from "@/lib/server/session";
import { syncAppearanceCookie } from "@/lib/server/appearance-session";
import { getErrorMessage } from "@workspace/commons/errors";

const backendSessionApi = createBackendSessionApi(serverFetch);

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
    const token = await backendSessionApi.login({
      identifier,
      password,
      deviceType: body?.deviceType,
      deviceId: body?.deviceId,
    });

    const response = NextResponse.json({
      userId: token.userId,
      sessionId: token.sessionId,
      username: identifier,
    });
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
    // 浏览器指纹持久化为 Cookie，供后续 serverFetch 带上 X-Device-Id 头透传至后端日志链路。
    const deviceId = body?.deviceId || crypto.randomUUID();
    response.cookies.set("drizzlepal_device_id", String(deviceId), {
      path: "/",
      httpOnly: true,
      sameSite: "lax",
      maxAge: 60 * 60 * 24 * 365,
    });
    await syncAppearanceCookie(response, token.accessToken);
    return response;
  } catch (error) {
    return NextResponse.json(
      { message: getErrorMessage(error, "用户名或密码错误") },
      { status: 401 },
    );
  }
}
