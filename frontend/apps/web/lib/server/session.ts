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
