// Server-only auth session helpers (httpOnly cookie storage)

import { cookies } from "next/headers";

export const ACCESS_TOKEN_COOKIE = "drizzlepal_access_token";
export const REFRESH_TOKEN_COOKIE = "drizzlepal_refresh_token";
export const DEVICE_FINGERPRINT_COOKIE = "drizzlepal_device_fingerprint";
/** 匿名访客令牌 Cookie：未登录时由 /api/session/info 自动申领，主体为 anonymous.user。 */
export const ANONYMOUS_TOKEN_COOKIE = "drizzlepal_anonymous_token";

const ACCESS_TOKEN_MAX_AGE = 60 * 60 * 12;
const REFRESH_TOKEN_MAX_AGE = 60 * 60 * 24 * 30;

export const cookieOptions = {
  httpOnly: true,
  secure: process.env.NODE_ENV === "production",
  sameSite: "lax" as const,
  path: "/",
};

/**
 * 根据后端返回的令牌到期时间计算 cookie maxAge（秒）。后端"认证过期时间"
 * 设置（auth.security.sessionTtl）控制整体会话时长，令牌实际到期时间随之
 * 变化，cookie 生命周期须与其对齐；解析失败时回落默认时长。
 */
export function cookieMaxAgeFrom(expiresAt?: string | null, fallbackSeconds?: number): number {
  if (!expiresAt) return fallbackSeconds ?? ACCESS_TOKEN_MAX_AGE;
  const ms = Date.parse(expiresAt);
  if (Number.isNaN(ms)) return fallbackSeconds ?? ACCESS_TOKEN_MAX_AGE;
  return Math.max(1, Math.round((ms - Date.now()) / 1000));
}

export async function getAccessToken(): Promise<string | null> {
  const store = await cookies();
  return store.get(ACCESS_TOKEN_COOKIE)?.value ?? null;
}

/**
 * 读取匿名访客令牌（未登录访问者的身份载体）。
 *
 * 令牌由后端 `POST /api/auth/anonymous` 签发，主体固定为 anonymous.user，
 * 权限不在令牌里固化，而是每次按「匿名访客」角色实时解析 —— 因此给该角色
 * 增删资源码会立刻对游客生效。
 */
export async function getAnonymousToken(): Promise<string | null> {
  const store = await cookies();
  return store.get(ANONYMOUS_TOKEN_COOKIE)?.value ?? null;
}

export async function getRefreshToken(): Promise<string | null> {
  const store = await cookies();
  return store.get(REFRESH_TOKEN_COOKIE)?.value ?? null;
}

export async function getDeviceFingerprint(): Promise<string | null> {
  const store = await cookies();
  return store.get(DEVICE_FINGERPRINT_COOKIE)?.value ?? null;
}

export const accessTokenCookieOptions = {
  ...cookieOptions,
  maxAge: ACCESS_TOKEN_MAX_AGE,
};

export const refreshTokenCookieOptions = {
  ...cookieOptions,
  maxAge: REFRESH_TOKEN_MAX_AGE,
};

export const expiredCookieOptions = {
  ...cookieOptions,
  maxAge: 0,
};

const BACKEND_BASE = (
  process.env.GATEWAY_BASE_URL ||
  process.env.NEXT_PUBLIC_GATEWAY_BASE_URL ||
  "http://127.0.0.1:9005"
).replace(/\/+$/, "");

export interface SessionTokenBundle {
  accessToken: string;
  accessTokenExpiresAt?: string;
  refreshToken?: string;
  refreshTokenExpiresAt?: string;
}

export type RefreshTokenFn = (refreshToken: string) => Promise<SessionTokenBundle>;

/** 默认刷新实现：直连后端 /api/auth/refresh（供 serverFetch 等服务端链路复用）。 */
async function refreshTokenViaBackend(refreshToken: string): Promise<SessionTokenBundle> {
  const response = await fetch(`${BACKEND_BASE}/api/auth/refresh`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ refreshToken }),
    cache: "no-store",
  });
  const text = await response.text();
  const payload = text ? (JSON.parse(text) as unknown) : null;
  const unwrapped =
    payload && typeof payload === "object" && "data" in payload
      ? (payload as { data?: unknown }).data
      : payload;
  const data = unwrapped as Partial<SessionTokenBundle> | null;
  if (!response.ok || !data || typeof data.accessToken !== "string" || !data.accessToken) {
    throw new Error("refresh failed");
  }
  return {
    accessToken: data.accessToken,
    accessTokenExpiresAt: data.accessTokenExpiresAt,
    refreshToken: data.refreshToken || undefined,
    refreshTokenExpiresAt: data.refreshTokenExpiresAt,
  };
}

/**
 * 使用刷新令牌换取新的会话令牌。失败返回 null（不抛出），
 * 由调用方按会话失效处理。
 */
export async function refreshSessionTokens(
  refreshToken: string,
  refresh: RefreshTokenFn = refreshTokenViaBackend,
): Promise<SessionTokenBundle | null> {
  if (!refreshToken) return null;
  try {
    const token = await refresh(refreshToken);
    if (!token || typeof token.accessToken !== "string" || !token.accessToken) {
      return null;
    }
    return {
      accessToken: token.accessToken,
      accessTokenExpiresAt: token.accessTokenExpiresAt,
      refreshToken: token.refreshToken || undefined,
      refreshTokenExpiresAt: token.refreshTokenExpiresAt,
    };
  } catch {
    return null;
  }
}

/**
 * 把续期后的令牌写回浏览器 Cookie。
 * 在 Route Handler / Server Action 上下文中生效；Server Component 渲染阶段
 * 不允许写 Cookie，Next.js 会抛错，此处静默忽略（本次请求仍用新令牌重试）。
 */
export async function persistSessionTokens(token: SessionTokenBundle): Promise<void> {
  try {
    const store = await cookies();
    store.set(ACCESS_TOKEN_COOKIE, token.accessToken, {
      ...accessTokenCookieOptions,
      maxAge: cookieMaxAgeFrom(token.accessTokenExpiresAt),
    });
    if (token.refreshToken) {
      store.set(REFRESH_TOKEN_COOKIE, token.refreshToken, {
        ...refreshTokenCookieOptions,
        maxAge: cookieMaxAgeFrom(token.refreshTokenExpiresAt),
      });
    }
  } catch {
    // Server Component 渲染阶段不可写 Cookie，静默忽略
  }
}
