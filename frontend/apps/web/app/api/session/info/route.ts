import { NextResponse } from "next/server";

import { ApiError, getErrorMessage } from "@workspace/commons/errors";
import type { SessionAuthInfo } from "@workspace/domains-auth/domain";

import { serverFetch } from "@/lib/server/fetch";
import {
  ANONYMOUS_TOKEN_COOKIE,
  cookieOptions,
  getAccessToken,
  getAnonymousToken,
} from "@/lib/server/session";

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

/**
 * 读取当前访问者的认证信息（角色/权限/动作级资源码）。
 *
 * 登录用户：httpOnly Cookie 中的访问令牌。
 * 未登录访客：自动申领匿名访客令牌并写入 Cookie，返回「匿名访客」角色的资源码，
 * 供前端渲染游客可见的菜单与按钮 —— 与后端鉴权共用同一份资源码。
 */
export async function GET() {
  const sessionToken = await getAccessToken();
  try {
    if (sessionToken) {
      const data = await serverFetch<SessionAuthInfo>("/auth/info", {
        token: sessionToken,
        allowUnauthorized: true,
      });
      return NextResponse.json({ success: true, data });
    }

    const existingAnonymousToken = await getAnonymousToken();
    const anonymousToken = existingAnonymousToken ?? (await issueAnonymousToken());

    const data = await serverFetch<SessionAuthInfo>("/auth/info", {
      token: anonymousToken ?? "",
      allowUnauthorized: true,
    });

    const response = NextResponse.json({ success: true, data });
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
