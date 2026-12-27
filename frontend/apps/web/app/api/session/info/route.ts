import { NextResponse } from "next/server";

import { ApiError, getErrorMessage, isAuthError } from "@workspace/commons/errors";
import type { SessionAuthInfo } from "@workspace/domains-auth/domain";
import { createBackendSessionApi } from "@workspace/domains-auth/infrastructure";

import { serverFetch } from "@/lib/server/fetch";
import { setAppearanceCookie, syncAppearanceCookie } from "@/lib/server/appearance-session";
import {
  ACCESS_TOKEN_COOKIE,
  ANONYMOUS_TOKEN_COOKIE,
  REFRESH_TOKEN_COOKIE,
  accessTokenCookieOptions,
  cookieMaxAgeFrom,
  cookieOptions,
  expiredCookieOptions,
  getAccessToken,
  getAnonymousToken,
  getRefreshToken,
  refreshTokenCookieOptions,
} from "@/lib/server/session";

const backendSessionApi = createBackendSessionApi(serverFetch);

/** 匿名访客令牌 Cookie 有效期（后端签发的是 30 分钟访问令牌，这里取 25 分钟提前失效）。 */
const ANONYMOUS_TOKEN_MAX_AGE = 25 * 60;

interface BackendAnonymousToken {
  userId: string;
  sessionId: string;
  accessToken: string;
  accessTokenExpiresAt?: string;
}

/**
 * 为未登录访问者申领后端签发的匿名访客令牌。
 *
 * 令牌主体固定为 `anonymous.user`，权限不写进令牌，而是每次按「匿名访客」
 * 角色实时解析 —— 因此给该角色增删资源码会立刻对游客生效。
 */
async function issueAnonymousToken(): Promise<string | null> {
  try {
    const issued = await serverFetch<BackendAnonymousToken>("/auth/anonymous", {
      token: "",
      method: "POST",
      allowUnauthorized: true,
    });
    return issued?.accessToken ?? null;
  } catch {
    // 拿不到匿名令牌不阻塞渲染：后续请求会退化为「无令牌」，由后端过滤器兜底
    return null;
  }
}

async function fetchAuthInfo(token: string): Promise<SessionAuthInfo> {
  return serverFetch<SessionAuthInfo>("/auth/info", {
    token,
    allowUnauthorized: true,
  });
}

/**
 * 读取当前访问者的认证信息（角色/权限/动作级资源码）。
 *
 * 登录用户：httpOnly Cookie 中的访问令牌；访问令牌过期时尝试用刷新令牌续期。
 * 会话确已失效：清掉过期登录 Cookie，回落为未登录访客。
 * 未登录访客：自动申领匿名访客令牌并写入 Cookie，返回「匿名访客」角色的资源码，
 * 供前端渲染游客可见的菜单与按钮 —— 与后端鉴权共用同一份资源码。
 */
export async function GET() {
  const sessionToken = await getAccessToken();
  let sessionExpired = false;

  if (sessionToken) {
    try {
      const data = await fetchAuthInfo(sessionToken);
      return NextResponse.json({ success: true, data });
    } catch (error) {
      if (!isAuthError(error)) {
        const status = error instanceof ApiError && error.status ? error.status : 502;
        return NextResponse.json(
          { message: getErrorMessage(error, "读取用户权限信息失败") },
          { status },
        );
      }
      sessionExpired = true;

      const refreshToken = await getRefreshToken();
      if (refreshToken) {
        try {
          const token = await backendSessionApi.refresh(refreshToken);
          const data = await fetchAuthInfo(token.accessToken);
          const response = NextResponse.json({ success: true, data });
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
        } catch {
          // 刷新失败说明会话确已失效，继续走匿名访客兜底
        }
      }
    }
  }

  try {
    const existingAnonymousToken = await getAnonymousToken();
    let anonymousToken = existingAnonymousToken ?? (await issueAnonymousToken());
    let data: SessionAuthInfo;
    try {
      data = await fetchAuthInfo(anonymousToken ?? "");
    } catch (error) {
      // 匿名令牌可能已过期：重新申领一次再取权限
      if (existingAnonymousToken && isAuthError(error)) {
        anonymousToken = await issueAnonymousToken();
        data = await fetchAuthInfo(anonymousToken ?? "");
      } else {
        throw error;
      }
    }

    const response = NextResponse.json({ success: true, data });
    if (sessionExpired) {
      response.cookies.set(ACCESS_TOKEN_COOKIE, "", expiredCookieOptions);
      response.cookies.set(REFRESH_TOKEN_COOKIE, "", expiredCookieOptions);
      setAppearanceCookie(response, null);
    }
    if (!existingAnonymousToken && anonymousToken) {
      response.cookies.set(ANONYMOUS_TOKEN_COOKIE, anonymousToken, {
        ...cookieOptions,
        maxAge: ANONYMOUS_TOKEN_MAX_AGE,
      });
    }
    return response;
  } catch (error) {
    const status = error instanceof ApiError && error.status ? error.status : 502;
    return NextResponse.json(
      { message: getErrorMessage(error, "读取用户权限信息失败") },
      { status },
    );
  }
}
