// Server-side fetch helper: reads the httpOnly access token from cookies and
// calls the backend gateway directly (mirrors next.config.mjs rewrites).

import { redirect } from "next/navigation";
import { cookies } from "next/headers";
import { getAccessToken } from "./session";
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
  if (path.startsWith("/workflow/")) return `${BACKEND_BASE}/api/workflow/${path.slice("/workflow/".length)}`;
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
  const resolvedToken = token === undefined ? await getAccessToken() : token;
  const deviceIdCookie = (await cookies()).get("drizzlepal_device_id")?.value;
  const deviceFingerprintCookie = (await cookies()).get("drizzlepal_device_fingerprint")?.value;
  // 从前端透传的 traceId 中读取，缺省则生成新的，确保追踪日志能按链路关联
  const traceIdCookie = (await cookies()).get("drizzlepal_trace_id")?.value;
  const resolvedTraceId = traceIdCookie ?? randomUUID();
  // 从前端透传的 User-Agent 中读取，确保后端追踪日志记录的是浏览器真实 UA 而非 Node 默认值
  const userAgentCookie = (await cookies()).get("drizzlepal_user_agent")?.value;
  const resolvedUserAgent = userAgentCookie ? decodeURIComponent(userAgentCookie) : undefined;
  // 从前端透传的客户端 IP 中读取（经 nginx X-Forwarded-For / X-Real-IP 透传），确保后端
  // 追踪日志记录的是浏览器真实 IP 而非 Next.js 服务端 IP
  const clientIpCookie = (await cookies()).get("drizzlepal_client_ip")?.value;
  const resolvedClientIp = clientIpCookie ? decodeURIComponent(clientIpCookie) : undefined;

  const MAX_RETRIES = 3;
  const RETRY_DELAY_MS = 1000;

  let lastError: unknown = null;
  for (let attempt = 0; attempt <= MAX_RETRIES; attempt++) {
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
          ...(resolvedToken ? { Authorization: `Bearer ${resolvedToken}` } : {}),
          ...(deviceIdCookie ? { "X-Device-Id": deviceIdCookie } : {}),
          ...(deviceFingerprintCookie ? { "X-Device-Fingerprint": deviceFingerprintCookie } : {}),
          ...(resolvedUserAgent ? { "User-Agent": resolvedUserAgent } : {}),
          ...(resolvedClientIp ? { "X-Forwarded-For": resolvedClientIp } : {}),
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
        if (!allowUnauthorized && isAuthExpired(response.status, message)) {
          redirect("/login?reason=expired");
        }
        throw new ApiError(detail, response.status);
      }

      if (data && typeof data === "object" && "success" in data) {
        const body = data as { success: boolean; data?: unknown; message?: string; traceId?: string };
        if (body.success === false) {
          const traceId = body.traceId;
          const baseMessage = body.message || "请求失败";
          const detail = traceId ? `${baseMessage} [traceId: ${traceId}]` : baseMessage;
          if (!allowUnauthorized && isAuthExpired(response.status, body.message)) {
            redirect("/login?reason=expired");
          }
          throw new ApiError(detail);
        }
        if ("data" in body) return body.data as T;
      }

      return data as T;
    } catch (err) {
      lastError = err;
      if (attempt < MAX_RETRIES && isNetworkError(err)) {
        await new Promise((r) => setTimeout(r, RETRY_DELAY_MS));
        continue;
      }
      throw err;
    } finally {
      clearTimeout(timer);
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
