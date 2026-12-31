// Pure auth helpers for the edge proxy (apps/web/src/proxy.ts). Kept free of
// `next/headers` (unavailable in proxy runtime) and of any Node-only global so
// the logic stays unit-testable under vitest.

export interface TokenBundle {
  accessToken: string;
  accessTokenExpiresAt?: string;
  refreshToken?: string;
  refreshTokenExpiresAt?: string;
}

export const ACCESS_TOKEN_COOKIE = "drizzlepal_access_token";
export const REFRESH_TOKEN_COOKIE = "drizzlepal_refresh_token";

const ACCESS_TOKEN_MAX_AGE = 60 * 60 * 12;
const REFRESH_TOKEN_MAX_AGE = 60 * 60 * 24 * 30;

export const tokenCookieBaseOptions = {
  httpOnly: true,
  secure: process.env.NODE_ENV === "production",
  sameSite: "lax" as const,
  path: "/",
};

export const expiredCookieOptions = {
  ...tokenCookieBaseOptions,
  maxAge: 0,
};

export function cookieMaxAgeSeconds(expiresAt?: string | null, fallbackSeconds?: number): number {
  if (!expiresAt) return fallbackSeconds ?? ACCESS_TOKEN_MAX_AGE;
  const ms = Date.parse(expiresAt);
  if (Number.isNaN(ms)) return fallbackSeconds ?? ACCESS_TOKEN_MAX_AGE;
  return Math.max(1, Math.round((ms - new Date().getTime()) / 1000));
}

export function accessTokenCookieOptions(maxAge?: number) {
  return { ...tokenCookieBaseOptions, maxAge: maxAge ?? ACCESS_TOKEN_MAX_AGE };
}

export function refreshTokenCookieOptions(maxAge?: number) {
  return { ...tokenCookieBaseOptions, maxAge: maxAge ?? REFRESH_TOKEN_MAX_AGE };
}

/**
 * Decodes the JWT payload (segment 2) and returns its numeric `exp` claim, or
 * `undefined` when the token is not a decodable JWT. Signature is deliberately
 * NOT verified here: the proxy only probes expiry; the backend authenticates.
 */
export function jwtExpSeconds(token: string): number | undefined {
  const payload = token.split(".")[1];
  if (!payload) return undefined;
  try {
    const padded = payload.replace(/-/g, "+").replace(/_/g, "/");
    const json = base64Decode(padded);
    const parsed = JSON.parse(json) as { exp?: number };
    return typeof parsed.exp === "number" ? parsed.exp : undefined;
  } catch {
    return undefined;
  }
}

export function isAccessTokenExpired(token: string | undefined | null, now = new Date().getTime()): boolean {
  if (!token) return true;
  const exp = jwtExpSeconds(token);
  if (exp === undefined) return false;
  return exp * 1000 <= now;
}

type InFlightRefreshKey = string;

export interface RefreshLogger {
  error: (...args: unknown[]) => void;
}

const inFlightRefresh = new Map<InFlightRefreshKey, Promise<TokenBundle | null>>();

/**
 * Exchanges a refresh token for a fresh token bundle, coalescing concurrent
 * calls that carry the same refresh token into a single upstream request.
 * Returns `null` when the backend rejects the refresh (session truly dead).
 */
export async function refreshTokens(
  refreshToken: string,
  backendBase: string,
  log: RefreshLogger = console,
): Promise<TokenBundle | null> {
  const key = refreshToken;
  const pending = inFlightRefresh.get(key);
  if (pending) return pending;

  const promise = doRefresh(refreshToken, backendBase).finally(() => {
    inFlightRefresh.delete(key);
  });
  inFlightRefresh.set(key, promise);
  return promise;

  async function doRefresh(token: string, base: string): Promise<TokenBundle | null> {
    try {
      const response = await fetch(`${base}/api/auth/refresh`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ refreshToken: token }),
        cache: "no-store",
      });
      const text = await response.text();
      const data = text ? (JSON.parse(text) as TokenBundle | null) : null;
      if (!response.ok || !data || !data.accessToken) return null;
      return {
        accessToken: data.accessToken,
        accessTokenExpiresAt: data.accessTokenExpiresAt,
        refreshToken: data.refreshToken || undefined,
        refreshTokenExpiresAt: data.refreshTokenExpiresAt,
      };
    } catch (error) {
      log.error("[proxy] token refresh failed:", error);
      return null;
    }
  }
}

function base64Decode(input: string): string {
  const bin = atob(input);
  const bytes = new Uint8Array(bin.length);
  for (let i = 0; i < bin.length; i += 1) bytes[i] = bin.charCodeAt(i);
  return new TextDecoder().decode(bytes);
}