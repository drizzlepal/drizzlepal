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
  type TokenBundle,
} from "./lib/server/session/proxy-auth-core";
import { randomUUID } from "node:crypto";
import { SESSION_REFRESHED_HEADER } from "./lib/client/session-events";

// Keep in sync with lib/server/session.ts. Importing that module here would pull
// in next/headers (unavailable in the proxy runtime), so the auth logic lives in
// a runtime-agnostic core module (src/lib/server/session/proxy-auth-core.ts).

const PROTECTED_PREFIXES = [
  "/agentic",
  "/auth",
  "/contents",
  "/medgo",
  "/messages",
  "/overview",
  "/port",
  "/profile",
  "/resumes",
  "/schedules",
  "/settings",
  "/tags",
  "/tools",
];

const BACKEND_BASE =
  process.env.GATEWAY_BASE_URL ||
  process.env.NEXT_PUBLIC_GATEWAY_BASE_URL ||
  "http://127.0.0.1:9005";

/**
 * 受保护路径 → 所需菜单资源码。未登录访客若被「匿名访客」角色授予了对应
 * menu.*，就放行到页面（页面内部接口由同一份资源码鉴权）；否则仍回首页。
 */
const PATH_MENU_RESOURCES: [RegExp, string][] = [
  [/^\/contents(\/|$)/, "menu.contents"],
  [/^\/tags(\/|$)/, "menu.tags"],
  [/^\/schedules(\/|$)/, "menu.schedules"],
  [/^\/resumes(\/|$)/, "menu.resumes"],
  [/^\/auth(\/|$)/, "menu.auth"],
  [/^\/settings(\/|$)/, "menu.admin.settings"],
  [/^\/overview(\/|$)/, "menu.admin.overview"],
  [/^\/agentic(\/|$)/, "menu.agentic"],
  [/^\/medgo(\/|$)/, "menu.medgo"],
  [/^\/tools(\/|$)/, "menu.tools"],
];

/** 读取「匿名访客」角色的资源码（后端对无令牌 /api/auth/info 直接返回）。 */
async function loadAnonymousResources(): Promise<Set<string>> {
  try {
    const response = await fetch(`${BACKEND_BASE}/api/auth/info`, {
      cache: "no-store",
    });
    if (!response.ok) {
      return new Set();
    }
    const payload = (await response.json()) as { resourceIds?: string[] };
    return new Set(payload.resourceIds ?? []);
  } catch {
    return new Set();
  }
}

/** 路径对应的菜单资源码；没有映射（任意受保护路径均可）时返回 null。 */
function requiredMenuResource(pathname: string): string | null {
  for (const [pattern, resource] of PATH_MENU_RESOURCES) {
    if (pattern.test(pathname)) {
      return resource;
    }
  }
  return null;
}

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
 * 从请求中读取或生成 traceId：优先透传浏览器发送的 X-Trace-Id 头，缺省生成新值。
 *
 * traceId 语义为「每条 HTTP 请求链路唯一」：一次页面加载（含其触发的 SSR/内部
 * API 调用）共享一个值，同会话的多次加载各自有独立值。Cookie 里的 trace_id
 * 只作为响应回写供前端消费，不作为本次解析来源——否则同一会话的所有请求共用
 * 一个 traceId，链路追踪失去单请求区分度。会话级聚合由浏览器指纹（Fp）承担。
 */
function resolveTraceId(req: NextRequest): string {
  const incoming = req.headers.get("x-trace-id");
  return incoming ?? randomUUID();
}

/**
 * 把续期后的 access/refresh token 写入转发请求的 Cookie 头，
 * 让本次 SSR 的 cookies()/serverFetch 直接使用新令牌而不是旧的过期令牌。
 */
function withRefreshedCookies(headers: Headers, bundle: TokenBundle): Headers {
  const updates: Record<string, string> = {
    [ACCESS_TOKEN_COOKIE]: bundle.accessToken,
  };
  if (bundle.refreshToken) {
    updates[REFRESH_TOKEN_COOKIE] = bundle.refreshToken;
  }
  const existing = headers.get("cookie") ?? "";
  const kept = existing
    .split(";")
    .map((part) => part.trim())
    .filter((part) => {
      if (!part) return false;
      const name = part.split("=")[0]?.trim();
      return name !== undefined && !(name in updates);
    });
  const merged = [
    ...kept,
    ...Object.entries(updates).map(([name, value]) => `${name}=${encodeURIComponent(value)}`),
  ].join("; ");
  headers.set("cookie", merged);
  return headers;
}

/** 续期成功时同时更新响应 Cookie 与转发请求上下文，并标记续期。 */
function applyRefreshedToken(
  response: NextResponse,
  bundle: TokenBundle,
): NextResponse {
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
  response.headers.set(SESSION_REFRESHED_HEADER, "1");
  return response;
}

export async function proxy(req: NextRequest) {
  const { pathname } = req.nextUrl;

  // 链路追踪与客户端标识：优先使用浏览器发送的 X-Trace-Id，缺省生成新的；
  // 同时读取浏览器 User-Agent 与客户端 IP（经 nginx X-Forwarded-For / X-Real-IP 透传），
  // 写入响应头和 cookie，供 SSR 的 serverFetch 复用到后端。
  // 浏览器指纹：未登录访客首次访问时也生成并持久化，确保后端日志链路
  // 始终有可关联的设备标识，不依赖登录状态。
  const traceId = resolveTraceId(req);
  const userAgent = req.headers.get("user-agent") ?? "";
  const clientIp =
    req.headers.get("x-forwarded-for")?.split(",")[0]?.trim() ??
    req.headers.get("x-real-ip") ??
    "";
  const existingFingerprint = req.cookies.get("drizzlepal_device_fingerprint")?.value;
  const headerFingerprint = req.headers.get("x-device-fingerprint")?.trim();
  const browserFingerprint = existingFingerprint ?? headerFingerprint ?? randomUUID();

  /**
   * 构造下游请求头，把本次解析的 traceId 与指纹注入 request headers：
   * - x-trace-id：Route Handler 日志、serverFetch、backend-proxy 统一从头读，
   *   避免三个来源（注入头 / request.cookies / next/headers cookies()）各自为政；
   * - x-device-fingerprint：无指纹 Cookie 的客户端（爬虫等不保留 Cookie）当次即可读。
   */
  function withTraceHeaders(): Headers {
    const headers = new Headers(req.headers);
    headers.set("x-trace-id", traceId);
    if (!existingFingerprint && !headerFingerprint) {
      headers.set("x-device-fingerprint", browserFingerprint);
    }
    return headers;
  }

  function setTraceIdAndUA(response: NextResponse): NextResponse {
    response.headers.set("x-trace-id", traceId);
    response.headers.append(
      "set-cookie",
      `drizzlepal_trace_id=${traceId}; Path=/; Max-Age=2592000; SameSite=Lax`,
    );
    response.headers.append(
      "set-cookie",
      `drizzlepal_user_agent=${encodeURIComponent(userAgent)}; Path=/; Max-Age=2592000; SameSite=Lax`,
    );
    response.headers.append(
      "set-cookie",
      `drizzlepal_client_ip=${encodeURIComponent(clientIp)}; Path=/; Max-Age=2592000; SameSite=Lax`,
    );
    // 仅当首次访问（无现有指纹 Cookie）时写入浏览器指纹，之后保持稳定不变。
    if (!existingFingerprint) {
      response.headers.append(
        "set-cookie",
        `drizzlepal_device_fingerprint=${encodeURIComponent(browserFingerprint)}; Path=/; Max-Age=31536000; SameSite=Lax`,
      );
    }
    return response;
  }

  // 内容附件原文件：浏览器 <img> 经 next.config 重写到后端时无法主动携带
  // Authorization 头，这里从 httpOnly Cookie 取出访问令牌注入请求头，避免
  // 草稿/私密内容的属主读取被后端按匿名主体判定为 400。公开内容即使没有
  // 令牌也照常透传，由后端匿名只读规则决定是否放行。
  if (/^\/api\/contents\/[^/]+\/attachments\/[^/]+\/raw$/.test(pathname)) {
    const headers = withTraceHeaders();
    const accessToken = req.cookies.get(ACCESS_TOKEN_COOKIE)?.value;
    let token = accessToken && !isAccessTokenExpired(accessToken) ? accessToken : null;
    let rotated: TokenBundle | null = null;

    if (!token) {
      const refreshToken = req.cookies.get(REFRESH_TOKEN_COOKIE)?.value;
      if (refreshToken) {
        rotated = await refreshTokens(refreshToken, BACKEND_BASE);
        if (rotated) {
          token = rotated.accessToken;
        }
      }
    }

    if (token) {
      headers.set("authorization", `Bearer ${token}`);
    }
    if (rotated) {
      withRefreshedCookies(headers, rotated);
    }
    const response = NextResponse.next({ request: { headers } });
    if (rotated) {
      applyRefreshedToken(response, rotated);
    }
    return setTraceIdAndUA(response);
  }

  if (!isProtectedPath(pathname)) {
    return setTraceIdAndUA(
      NextResponse.next({ request: { headers: withTraceHeaders() } }),
    );
  }

  const accessToken = req.cookies.get(ACCESS_TOKEN_COOKIE)?.value;
  const refreshToken = req.cookies.get(REFRESH_TOKEN_COOKIE)?.value;

  // Fresh enough token present — nothing to do.
  if (accessToken && !isAccessTokenExpired(accessToken)) {
    return setTraceIdAndUA(
      NextResponse.next({ request: { headers: withTraceHeaders() } }),
    );
  }

  // Access token expired (or missing) but we still have a refresh token: try an
  // automatic rotation before falling back to anonymous-guest checks.
  if (refreshToken) {
    const bundle = await refreshTokens(refreshToken, BACKEND_BASE);
    if (bundle) {
      // 新令牌同时写入转发请求 Cookie，供本次 SSR 的 cookies()/serverFetch 使用
      const headers = withRefreshedCookies(withTraceHeaders(), bundle);
      const response = NextResponse.next({ request: { headers } });
      applyRefreshedToken(response, bundle);
      return setTraceIdAndUA(response);
    }

    // Refresh failed (e.g. concurrent rotation across tabs revoked this token).
    // Do NOT clear cookies or redirect here: keep the stale refresh token so the
    // request can still be proxied to the backend (which will 401 and let the
    // client-side auth handler decide), and genuinely anonymous visitors can still
    // access pages their role is granted.
  }

  // 未登录（或刷新失败且无可用凭据）：如果「匿名访客」角色被授予了该路径的菜单资源码，
  // 就按游客身份放行；否则才重定向到登录页。
  const hasAnyToken = Boolean(accessToken || refreshToken);
  const requiredResource = requiredMenuResource(pathname);
  if (requiredResource) {
    const granted = await loadAnonymousResources();
    if (granted.has(requiredResource)) {
      const response = NextResponse.next({ request: { headers: withTraceHeaders() } });
      // 只有在确认无任何凭据时才清理残留 Cookie，避免误删尚可宽限的刷新令牌
      if (!hasAnyToken) {
        response.cookies.set(ACCESS_TOKEN_COOKIE, "", expiredCookieOptions);
        response.cookies.set(REFRESH_TOKEN_COOKIE, "", expiredCookieOptions);
      }
      return setTraceIdAndUA(response);
    }
  }

  // 无权限访问：重定向到登录页，并把原路径带上，登录成功后可跳回。
  const loginUrl = new URL("/login?reason=expired", req.url);
  loginUrl.searchParams.set("callback", pathname);
  const response = NextResponse.redirect(loginUrl);
  // 只有在确认无任何凭据时才清理 Cookie，保留宽限期内的刷新令牌供客户端重试
  if (!hasAnyToken) {
    response.cookies.set(ACCESS_TOKEN_COOKIE, "", expiredCookieOptions);
    response.cookies.set(REFRESH_TOKEN_COOKIE, "", expiredCookieOptions);
  }
  return setTraceIdAndUA(response);
}

export const config = {
  matcher: [
    // 匹配所有非静态资源路径，确保 traceId 中间件对全部请求生效
    "/((?!_next/static|_next/image|favicon.ico|.*\\.svg$).*)",
  ],
};