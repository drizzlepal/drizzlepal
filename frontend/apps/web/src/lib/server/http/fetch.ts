// Server-side fetch helper: reads the httpOnly access token from cookies and
// calls the backend gateway directly (mirrors next.config.mjs rewrites).

import { cookies, headers } from "next/headers";
import { getAccessToken, getAnonymousToken } from "../session/session";
import { ApiError } from "@workspace/commons/errors";
import { randomUUID } from "node:crypto";

const BACKEND_BASE =
  process.env.GATEWAY_BASE_URL ||
  process.env.NEXT_PUBLIC_GATEWAY_BASE_URL ||
  "http://127.0.0.1:9005";

// Backend signal for an expired/invalid token. Services are inconsistent about
// the HTTP status they return (401, 403 or even 400) but all share this message.
const TOKEN_INVALID_MESSAGE = "当前用户不存在或访问令牌无效";

function isAuthExpired(status: number, message: string | undefined): boolean {
  return status === 401 || message === TOKEN_INVALID_MESSAGE;
}

/** 把 `/tools?page=1` 拆成 `["/tools", "?page=1"]`，便于按路径段匹配路由规则。 */
function splitPathAndQuery(path: string): [string, string | null] {
  const index = path.indexOf("?");
  if (index < 0) return [path, null];
  return [path.slice(0, index), path.slice(index)];
}

function resolveBackendUrl(path: string): string {
  if (path.startsWith("/api/")) return `${BACKEND_BASE}${path}`;
  if (path.startsWith("/admin/")) return `${BACKEND_BASE}/api/admin/${path.slice("/admin/".length)}`;
  if (path.startsWith("/auth/")) return `${BACKEND_BASE}/api/auth/${path.slice("/auth/".length)}`;
  if (path === "/schedules" || path.startsWith("/schedules/")) {
    const rest = path.slice("/schedules".length);
    return `${BACKEND_BASE}/api/schedules${rest}`;
  }
  if (path.startsWith("/tag-categories/")) return `${BACKEND_BASE}/tag/categories/${path.slice("/tag-categories/".length)}`;
  if (path.startsWith("/tags/")) return `${BACKEND_BASE}/tag/${path.slice("/tags/".length)}`;
  // 工具域区分用户侧(/tools)与管理侧(/admin/tools)；后者已被上面的 /admin/ 分支接走，
  // 这里只补前缀。查询串要在匹配前剥离。
  const [toolsPathPart, toolsQuery] = splitPathAndQuery(path);
  if (toolsPathPart === "/tools" || toolsPathPart.startsWith("/tools/")) {
    return `${BACKEND_BASE}/api/tools${toolsPathPart.slice("/tools".length)}${toolsQuery ?? ""}`;
  }
  return `${BACKEND_BASE}${path}`;
}

export interface ServerFetchOptions extends RequestInit {
  token?: string | null;
  timeoutMs?: number;
  /**
   * Opt out of the global auth-expired handling. When false (default), an
   * unauthorized response (401, or the backend's "当前用户不存在或访问令牌无效"
   * on 403/400) redirects to the login page instead of surfacing an error.
   * Must be enabled by routes that legitimately expect such responses (login,
   * refresh, logout) so they can handle the failure themselves.
   */
  allowUnauthorized?: boolean;
}

export async function serverFetch<T>(
  path: string,
  options: ServerFetchOptions = {},
): Promise<T> {
  const { token, timeoutMs = 15000, allowUnauthorized = false, ...init } = options;
  // 优先使用显式 token，其次访问令牌 Cookie，再回退当前请求 Authorization 头。
  // RSC 经 /api/bff 内部请求时 Node fetch 不带 Cookie，只带 api-client 注入的
  // Authorization: Bearer <token>，必须从请求头兜底取出登录令牌。
  let sessionToken = token;
  if (sessionToken === undefined) {
    sessionToken = await getAccessToken();
    if (!sessionToken) {
      const authorization = (await headers()).get("authorization");
      const bearer = authorization?.match(/^Bearer\s+(.+)$/i)?.[1]?.trim();
      sessionToken = bearer || null;
    }
  }
  // 未登录时带上匿名访客令牌，让请求以 anonymous.user 主体参与鉴权
  //（后端签发，权限按「匿名访客」角色实时解析）
  const resolvedToken = sessionToken ?? (await getAnonymousToken());
  const deviceIdCookie = (await cookies()).get("drizzlepal_device_id")?.value;
  const deviceFingerprintCookie = (await cookies()).get("drizzlepal_device_fingerprint")?.value;
  // 从前端透传的 traceId 中读取：优先 proxy.ts 注入的 x-trace-id 请求头（本次请求
  // 的统一值），回退 Cookie（老请求上下文），缺省生成新的。确保与 Route Handler
  // 日志、后端网关日志使用同一个 traceId，形成完整链路。
  const traceIdCookie = (await cookies()).get("drizzlepal_trace_id")?.value;
  const resolvedTraceId =
    (await headers()).get("x-trace-id")?.trim() || traceIdCookie || randomUUID();
  // 从前端透传的 User-Agent 中读取，确保后端追踪日志记录的是浏览器真实 UA 而非 Node 默认值。
  // Cookie 缺失（如爬虫不保留 Cookie）时回退到当前请求头的真实 UA。
  const userAgentCookie = (await cookies()).get("drizzlepal_user_agent")?.value;
  const resolvedUserAgent = userAgentCookie
    ? decodeURIComponent(userAgentCookie)
    : (await headers()).get("user-agent") ?? undefined;
  // 从前端透传的客户端 IP 中读取（经 nginx X-Forwarded-For / X-Real-IP 透传），确保后端
  // 追踪日志记录的是浏览器真实 IP 而非 Next.js 服务端 IP。优先取 Cookie（由 proxy.ts
  // 写入），缺省回退到当前请求头的 x-forwarded-for。
  const clientIpCookie = (await cookies()).get("drizzlepal_client_ip")?.value;
  const resolvedClientIp =
    clientIpCookie ? decodeURIComponent(clientIpCookie) : (await headers()).get("x-forwarded-for")?.split(",")[0]?.trim() ?? undefined;
  // 浏览器指纹：优先取 Cookie（由 proxy.ts 写入）；缺省回退到 proxy.ts 注入的
  // x-device-fingerprint 请求头（爬虫等不保留 Cookie 的客户端），保证日志链路始终有指纹。
  const resolvedBrowserFingerprint =
    deviceFingerprintCookie
      ? decodeURIComponent(deviceFingerprintCookie)
      : deviceIdCookie
      ? decodeURIComponent(deviceIdCookie)
      : (await headers()).get("x-device-fingerprint")?.trim() || undefined;

  const MAX_RETRIES = 3;
  const RETRY_DELAY_MS = 1000;

  let lastError: unknown = null;

  /**
   * 使用指定令牌执行一次完整请求。如遇 401 且未启用 allowUnauthorized，
   * 会尝试用 /api/session/refresh 刷新访问令牌，刷新成功后用新令牌重试一次。
   * 刷新失败或重试后仍 401，则抛出原始 ApiError。
   * 网络错误不在此处重试，由外层循环统一处理。
   */
  async function doFetchWithToken(token: string | null): Promise<T> {
    const controller = new AbortController();
    const timer = setTimeout(() => controller.abort(), timeoutMs);

    try {
      const response = await fetch(resolveBackendUrl(path), {
        ...init,
        signal: controller.signal,
        headers: {
          ...(init.body instanceof FormData
            ? {}
            : { "Content-Type": "application/json" }),
          ...(token ? { Authorization: `Bearer ${token}` } : {}),
          ...(resolvedBrowserFingerprint
            ? { "X-Device-Fingerprint": resolvedBrowserFingerprint }
            : {}),
          ...(resolvedClientIp ? { "X-Forwarded-For": resolvedClientIp } : {}),
          ...(resolvedUserAgent ? { "User-Agent": resolvedUserAgent } : {}),
          "X-Trace-Id": resolvedTraceId,
          ...init.headers,
        },
        cache: "no-store",
      });

      const text = await response.text();
      const data = text ? safeJsonParse(text) : null;

      if (!response.ok) {
        const message = (data as { message?: string } | null)?.message;
        const traceId = (data as { traceId?: string } | null)?.traceId;
        const baseMessage = message || `请求失败 (${response.status})`;
        const detail = traceId ? `${baseMessage} [traceId: ${traceId}]` : baseMessage;

        // 认证过期且未启用 allowUnauthorized：尝试用刷新令牌续期后重试一次
        if (
          isAuthExpired(response.status, message) &&
          !allowUnauthorized &&
          token !== null
        ) {
          try {
            const refreshRes = await fetch(`${resolveBackendUrl("/api/session/refresh")}`, {
              method: "POST",
              headers: { "Content-Type": "application/json" },
              // 同域请求会自动携带 httpOnly 的 refresh token cookie
              credentials: "include",
            });
            if (refreshRes.ok) {
              const refreshJson = (await refreshRes.json()) as {
                ok?: boolean;
                accessToken?: string;
              };
              if (refreshJson.ok && refreshJson.accessToken) {
                // 用新令牌递归重试一次（不再递归刷新，避免死循环）
                return await doFetchWithToken(refreshJson.accessToken);
              }
            }
          } catch {
            // 刷新失败，继续抛出原始 401 错误
          }
        }

        throw new ApiError(detail, response.status);
      }

      if (data && typeof data === "object" && "success" in data) {
        const body = data as { success: boolean; data?: unknown; message?: string; traceId?: string };
        if (body.success === false) {
          const traceId = body.traceId;
          const baseMessage = body.message || "请求失败";
          const detail = traceId ? `${baseMessage} [traceId: ${traceId}]` : baseMessage;
          throw new ApiError(detail);
        }
        if ("data" in body) return body.data as T;
      }

      return data as T;
    } finally {
      clearTimeout(timer);
    }
  }

  for (let attempt = 0; attempt <= MAX_RETRIES; attempt++) {
    try {
      return await doFetchWithToken(resolvedToken);
    } catch (err) {
      lastError = err;
      // 401 认证错误（已在 doFetchWithToken 内尝试刷新）不应重试，直接抛出
      if (err instanceof ApiError && err.status === 401) {
        throw err;
      }
      if (attempt < MAX_RETRIES && isNetworkError(err)) {
        await new Promise((r) => setTimeout(r, RETRY_DELAY_MS));
        continue;
      }
      throw err;
    }
  }
  throw lastError;
}

function isNetworkError(err: unknown): boolean {
  if (err instanceof TypeError && typeof err.message === "string" && err.message.includes("fetch failed")) {
    return true;
  }
  const cause = (err as { cause?: { code?: string } | null })?.cause;
  if (cause && typeof cause === "object" && "code" in cause) {
    return cause.code === "ECONNREFUSED" || cause.code === "ENOTFOUND";
  }
  return false;
}

function safeJsonParse(text: string): unknown {
  try {
    return JSON.parse(text);
  } catch {
    return null;
  }
}
