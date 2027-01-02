// 浏览器请求 → proxy.ts → Route Handler → 后端网关 的统一转发实现。
//
// 原先 next.config.mjs 的 rewrites 把同源 /api/* 直接代理到网关；
// 现在由 Route Handler 承担同样的转发职责，并在服务端补充读取 httpOnly
// Cookie 中的访问令牌、设备指纹、trace/UA/IP 等头，再流式透传请求和响应。

import type { NextRequest } from "next/server";
import { randomUUID } from "node:crypto";
import {
  ACCESS_TOKEN_COOKIE,
  ANONYMOUS_TOKEN_COOKIE,
  DEVICE_FINGERPRINT_COOKIE,
} from "../session/session";

const BACKEND_BASE = (
  process.env.GATEWAY_BASE_URL ||
  process.env.NEXT_PUBLIC_GATEWAY_BASE_URL ||
  "http://127.0.0.1:9005"
).replace(/\/+$/, "");

const TRACE_ID_COOKIE = "drizzlepal_trace_id";
const USER_AGENT_COOKIE = "drizzlepal_user_agent";
const CLIENT_IP_COOKIE = "drizzlepal_client_ip";

/** 保持与旧 next.config.mjs rewrites 一致的同源路径 → 后端路径映射。 */
const PATH_PREFIX_MAP: Array<[string, string]> = [
  ["/api/tag-categories", "/tag/categories"],
  ["/api/canvases", "/api/canvases"],
  ["/api/crypto", "/api/crypto"],
  ["/api/resources", "/auth/resources"],
  ["/api/permissions", "/auth/permissions"],
  ["/api/roles", "/auth/roles"],
  ["/api/users", "/auth/users"],
  ["/api/auth", "/api/auth"],
  ["/api/contents", "/api/contents"],
  ["/api/admin", "/api/admin"],
  ["/api/tags", "/tag"],
  ["/api/settings", "/auth/settings"],
  ["/api/documents", "/content/documents"],
  ["/api/task-center", "/api/admin/task-center"],
  ["/api/files", "/content/files"],
  ["/api/attachments", "/content/attachments"],
  ["/api/tools", "/api/tools"],
];

const EXCLUDED_REQUEST_HEADERS = new Set([
  "host",
  "connection",
  "keep-alive",
  "proxy-authenticate",
  "proxy-authorization",
  "te",
  "trailer",
  "transfer-encoding",
  "upgrade",
  "content-length",
  "cookie",
  "accept-encoding",
]);

const EXCLUDED_RESPONSE_HEADERS = new Set([
  "connection",
  "keep-alive",
  "proxy-authenticate",
  "proxy-authorization",
  "te",
  "trailer",
  "transfer-encoding",
  "upgrade",
  "content-encoding",
  "content-length",
]);

function matchesPrefix(pathname: string, prefix: string): boolean {
  return pathname === prefix || pathname.startsWith(`${prefix}/`);
}

/**
 * 把浏览器同源路径解析为后端网关路径。
 * 返回 null 表示该路径不属于需要转发到网关的 API。
 */
export function resolveBackendPath(pathname: string): string | null {
  for (const [prefix, target] of PATH_PREFIX_MAP) {
    if (matchesPrefix(pathname, prefix)) {
      return `${target}${pathname.slice(prefix.length)}`;
    }
  }
  if (pathname.startsWith("/api/")) {
    return pathname;
  }
  return null;
}

function safeDecode(value: string): string {
  try {
    return decodeURIComponent(value);
  } catch {
    return value;
  }
}

function buildUpstreamHeaders(request: NextRequest): Headers {
  const headers = new Headers();
  request.headers.forEach((value, key) => {
    if (EXCLUDED_REQUEST_HEADERS.has(key.toLowerCase())) {
      return;
    }
    headers.set(key, value);
  });

  // 附件等由 proxy.ts 预先注入过 Authorization，优先保留；否则从 httpOnly
  // Cookie 中取登录令牌，未登录时回退匿名访客令牌。
  if (!headers.has("authorization")) {
    const accessToken = request.cookies.get(ACCESS_TOKEN_COOKIE)?.value;
    const anonymousToken = request.cookies.get(ANONYMOUS_TOKEN_COOKIE)?.value;
    const token = accessToken || anonymousToken;
    if (token) {
      headers.set("authorization", `Bearer ${token}`);
    }
  }

  const deviceFingerprint = request.cookies.get(DEVICE_FINGERPRINT_COOKIE)?.value;
  // 浏览器指纹作为统一的设备标识透传至后端（不再回落 deviceId）。
  // Cookie 缺失（爬虫等不保留 Cookie 的客户端）时回退读 proxy.ts 注入的
  // x-device-fingerprint 请求头，保证后端日志链路始终有设备标识。
  const headerFingerprint = request.headers.get("x-device-fingerprint")?.trim();
  const browserFingerprint = deviceFingerprint
    ? safeDecode(deviceFingerprint)
    : headerFingerprint || null;
  if (browserFingerprint) headers.set("x-device-fingerprint", browserFingerprint);

  const userAgentCookie = request.cookies.get(USER_AGENT_COOKIE)?.value;
  const userAgent = userAgentCookie
    ? safeDecode(userAgentCookie)
    : request.headers.get("user-agent");
  if (userAgent) headers.set("user-agent", userAgent);

  const clientIpCookie = request.cookies.get(CLIENT_IP_COOKIE)?.value;
  const clientIp =
    clientIpCookie
      ? safeDecode(clientIpCookie)
      : request.headers.get("x-forwarded-for")?.split(",")[0]?.trim() ??
        request.headers.get("x-real-ip");
  if (clientIp) headers.set("x-forwarded-for", clientIp);

  // traceId 优先读 proxy.ts 注入的 x-trace-id 请求头（本次请求的统一值），
  // 回退 Cookie，保证与 Route Handler 日志、后端网关日志链路一致。
  const traceId =
    request.headers.get("x-trace-id")?.trim() ||
    request.cookies.get(TRACE_ID_COOKIE)?.value ||
    randomUUID();
  headers.set("x-trace-id", traceId);

  return headers;
}

function buildResponseHeaders(upstream: Response): Headers {
  const headers = new Headers();
  upstream.headers.forEach((value, key) => {
    const lower = key.toLowerCase();
    if (EXCLUDED_RESPONSE_HEADERS.has(lower) || lower === "set-cookie") {
      return;
    }
    headers.append(key, value);
  });
  const setCookies = upstream.headers.getSetCookie?.() ?? [];
  for (const cookie of setCookies) {
    headers.append("set-cookie", cookie);
  }
  return headers;
}

/**
 * 将当前请求转发到网关并原样流式返回响应。
 * `explicitTargetPath` 用于专用 Route Handler 指定精确的后端路径。
 */
export async function proxyBackendRequest(
  request: NextRequest,
  explicitTargetPath?: string,
): Promise<Response> {
  const requestUrl = new URL(request.url);
  const mappedPath = explicitTargetPath ?? resolveBackendPath(requestUrl.pathname);
  if (!mappedPath) {
    return Response.json({ message: "接口不存在" }, { status: 404 });
  }

  const baseUrl = new URL(BACKEND_BASE);
  const targetUrl = new URL(`${mappedPath}${requestUrl.search}`, baseUrl);
  if (targetUrl.origin !== baseUrl.origin) {
    return Response.json({ message: "非法的请求路径" }, { status: 400 });
  }

  const method = request.method.toUpperCase();
  const hasBody = method !== "GET" && method !== "HEAD" && request.body !== null;
  const upstreamInit: RequestInit & { duplex?: "half" } = {
    method,
    headers: buildUpstreamHeaders(request),
    body: hasBody ? request.body : undefined,
    redirect: "manual",
    cache: "no-store",
  };
  if (hasBody) {
    upstreamInit.duplex = "half";
  }

  let upstream: Response;
  try {
    upstream = await fetch(targetUrl.toString(), upstreamInit);
  } catch {
    return Response.json({ message: "后端服务不可用" }, { status: 502 });
  }

  const nullBodyStatus =
    upstream.status === 204 || upstream.status === 205 || upstream.status === 304;
  return new Response(nullBodyStatus ? null : upstream.body, {
    status: upstream.status,
    statusText: upstream.statusText,
    headers: buildResponseHeaders(upstream),
  });
}
