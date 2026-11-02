import { NextResponse, type NextRequest } from "next/server";
import {
  ACCESS_TOKEN_COOKIE,
  REFRESH_TOKEN_COOKIE,
  accessTokenCookieOptions,
  cookieMaxAgeSeconds,
  expiredCookieOptions,
  isAccessTokenExpired,
  refreshTokenCookieOptions,
  refreshTokens,
} from "./src/lib/server/proxy-auth-core";
import { randomUUID } from "node:crypto";

// Keep in sync with lib/server/session.ts. Importing that module here would pull
// in next/headers (unavailable in the proxy runtime), so the auth logic lives in
// a runtime-agnostic core module (src/lib/server/proxy-auth-core.ts).

const PROTECTED_PREFIXES = ["/auth", "/contents", "/resumes", "/schedules", "/settings", "/tags", "/workflow"];

const BACKEND_BASE =
  process.env.GATEWAY_BASE_URL ||
  process.env.NEXT_PUBLIC_GATEWAY_BASE_URL ||
  "http://127.0.0.1:9005";

function isProtectedPath(pathname: string): boolean {
  // 匿名公开只读路径：内容详情页（/contents/<id> 单段）放行，
  // 内容可见性由 auth 域「匿名访客」RBAC（api.content.public.read）控制。
  if (/^\/contents\/[^/]+$/.test(pathname)) {
    return false;
  }
  return PROTECTED_PREFIXES.some(
    (prefix) => pathname === prefix || pathname.startsWith(prefix + "/"),
  );
}

/**
 * 从请求中读取或生成 traceId。
 * 优先使用浏览器发送的 X-Trace-Id 头，缺省则生成新的。
 */
function resolveTraceId(req: NextRequest): string {
  const incoming = req.headers.get("x-trace-id");
  return incoming ?? randomUUID();
}

export async function proxy(req: NextRequest) {
  const { pathname } = req.nextUrl;

  // 链路追踪：优先使用浏览器发送的 X-Trace-Id，缺省生成新的。
  // 写入响应头和 cookie，供后续请求（含 SSR serverFetch）复用。
  const traceId = resolveTraceId(req);

  if (!isProtectedPath(pathname)) {
    const response = NextResponse.next();
    response.headers.set("x-trace-id", traceId);
    response.headers.append(
      "set-cookie",
      `drizzlepal_trace_id=${traceId}; Path=/; Max-Age=2592000; SameSite=Lax`,
    );
    return response;
  }

  const accessToken = req.cookies.get(ACCESS_TOKEN_COOKIE)?.value;
  const refreshToken = req.cookies.get(REFRESH_TOKEN_COOKIE)?.value;

  // Fresh enough token present — nothing to do.
  if (accessToken && !isAccessTokenExpired(accessToken)) {
    const response = NextResponse.next();
    response.headers.set("x-trace-id", traceId);
    response.headers.append(
      "set-cookie",
      `drizzlepal_trace_id=${traceId}; Path=/; Max-Age=2592000; SameSite=Lax`,
    );
    return response;
  }

  // Access token expired (or missing) but we still have a refresh token: try an
  // automatic rotation before bouncing to the login page.
  if (refreshToken) {
    const bundle = await refreshTokens(refreshToken, BACKEND_BASE);
    if (bundle) {
      const response = NextResponse.next();
      response.cookies.set(ACCESS_TOKEN_COOKIE, bundle.accessToken, {
        ...accessTokenCookieOptions(),
        maxAge: cookieMaxAgeSeconds(bundle.accessTokenExpiresAt),
      });
      if (bundle.refreshToken) {
        response.cookies.set(REFRESH_TOKEN_COOKIE, bundle.refreshToken, {
          ...refreshTokenCookieOptions(),
          maxAge: cookieMaxAgeSeconds(bundle.refreshTokenExpiresAt),
        });
      }
      response.headers.set("x-trace-id", traceId);
      response.headers.append(
        "set-cookie",
        `drizzlepal_trace_id=${traceId}; Path=/; Max-Age=2592000; SameSite=Lax`,
      );
      return response;
    }

    // Refresh failed — the session is genuinely dead. Drop the stale cookies so
    // the login page starts clean.
    const response = NextResponse.redirect(new URL("/login?reason=expired", req.url));
    response.cookies.set(ACCESS_TOKEN_COOKIE, "", expiredCookieOptions);
    response.cookies.set(REFRESH_TOKEN_COOKIE, "", expiredCookieOptions);
    response.headers.set("x-trace-id", traceId);
    response.headers.append(
      "set-cookie",
      `drizzlepal_trace_id=${traceId}; Path=/; Max-Age=2592000; SameSite=Lax`,
    );
    return response;
  }

  // No refresh token at all — never signed in (or cookies were cleared).
  const url = req.nextUrl.clone();
  url.pathname = "/";
  const response = NextResponse.redirect(url);
  response.headers.set("x-trace-id", traceId);
  response.headers.append(
    "set-cookie",
    `drizzlepal_trace_id=${traceId}; Path=/; Max-Age=2592000; SameSite=Lax`,
  );
  return response;
}

export const config = {
  matcher: [
    // 匹配所有非静态资源路径，确保 traceId 中间件对全部请求生效
    "/((?!_next/static|_next/image|favicon.ico|.*\\.svg$).*)",
  ],
};