// Server-only auth session helpers (httpOnly cookie storage)

import { cookies } from "next/headers";

export const ACCESS_TOKEN_COOKIE = "drizzlepal_access_token";
export const REFRESH_TOKEN_COOKIE = "drizzlepal_refresh_token";

const ACCESS_TOKEN_MAX_AGE = 60 * 60 * 12;
const REFRESH_TOKEN_MAX_AGE = 60 * 60 * 24 * 30;

export const cookieOptions = {
  httpOnly: true,
  secure: process.env.NODE_ENV === "production",
  sameSite: "lax" as const,
  path: "/",
};

export async function getAccessToken(): Promise<string | null> {
  const store = await cookies();
  return store.get(ACCESS_TOKEN_COOKIE)?.value ?? null;
}

export async function getRefreshToken(): Promise<string | null> {
  const store = await cookies();
  return store.get(REFRESH_TOKEN_COOKIE)?.value ?? null;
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
