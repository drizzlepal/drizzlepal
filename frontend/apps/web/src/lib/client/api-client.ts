// 客户端/服务端同构的 API 中间件代理：
// - 浏览器侧：通过同源 Route Handler `/api/bff/[scope]/[method]` 调用服务端
//   API 实现（浏览器 → proxy.ts → Route Handler → 9005），并把错误信封还原为 ApiError；
//   遇到 401 时自动走同源 /api/session/refresh 刷新并重试一次；
// - 服务端（RSC/Server Action）：同通过 fetch 调用同源 Route Handler，统一走
//   Route Handler 拦截链路（proxy.ts 注入的追踪头在服务端按需手动透传），不再进程内直调。
//
// 调用方看到的仍是正常的 Promise<T> / reject(ApiError) 语义。

import { ApiError } from "@workspace/commons/errors";

import { buildRpcRequest } from "../utils/rpc-codec";
import type { ApiActionResult, SerializedApiError } from "../server/api/api-action-types";
import {
  notifySessionRefreshedIfMarked,
  refreshAccessToken,
} from "./fetch-with-auth-refresh";

function deserializeApiError(payload: SerializedApiError): ApiError {
  const error = new ApiError(payload.message, payload.status);
  if (payload.name) error.name = payload.name;
  return error;
}

async function readActionResult(response: Response): Promise<ApiActionResult | null> {
  try {
    return (await response.json()) as ApiActionResult;
  } catch {
    return null;
  }
}

function isUnauthorizedResult(
  response: Response,
  result: ApiActionResult | null,
): boolean {
  if (response.status === 401) return true;
  return Boolean(
    result &&
      typeof result === "object" &&
      result.ok === false &&
      result.error?.status === 401,
  );
}

async function callServerApi(
  scope: string,
  method: string,
  args: unknown[],
): Promise<unknown> {
  const { body, contentType } = buildRpcRequest(args);
  const headers: Record<string, string> = {};
  if (contentType) {
    headers["Content-Type"] = contentType;
  }

  let token: string | null = null;
  let baseUrl = "";
  if (typeof window === "undefined") {
    // 服务端（RSC / Server Action）：Node fetch 不支持相对 URL，必须拼成绝对 URL；
    // 从 headers 读取当前请求的 host / proto，与 httpOnly Cookie 一起手动注入。
    const { cookies, headers: headerApi } = await import("next/headers");
    const store = await cookies();
    token = store.get("drizzlepal_access_token")?.value ?? null;
    const headerStore = await headerApi();
    const host = headerStore.get("host");
    const proto = headerStore.get("x-forwarded-proto") || "http";
    baseUrl = host ? `${proto}://${host}` : "";
    const deviceFingerprint = store.get("drizzlepal_device_fingerprint")?.value;
    const traceId =
      headerStore.get("x-trace-id")?.trim() ||
      store.get("drizzlepal_trace_id")?.value;
    const userAgent = store.get("drizzlepal_user_agent")?.value;
    const clientIp = store.get("drizzlepal_client_ip")?.value;
    if (deviceFingerprint) headers["x-device-fingerprint"] = deviceFingerprint;
    if (traceId) headers["x-trace-id"] = traceId;
    if (userAgent) headers["user-agent"] = decodeURIComponent(userAgent);
    if (clientIp) headers["x-forwarded-for"] = decodeURIComponent(clientIp);
  }

  if (token) {
    headers["authorization"] = `Bearer ${token}`;
  }

  const url = baseUrl
    ? `${baseUrl}/api/bff/${encodeURIComponent(scope)}/${encodeURIComponent(method)}`
    : `/api/bff/${encodeURIComponent(scope)}/${encodeURIComponent(method)}`;

  // 网络层错误（fetch 失败等）不包装为 ApiError，由上层（如 canvas-api 的 wrap）
  // 决定如何向用户展示友好提示；HTTP 层面的业务错误仍按信封格式处理。
  const send = async (): Promise<Response> =>
    fetch(url, {
      method: "POST",
      headers,
      body,
      // 浏览器自动携带 httpOnly Cookie；服务端已手动注入 token，无需 credentials
      ...(typeof window !== "undefined" ? { credentials: "include" } : {}),
      cache: "no-store",
    });

  let response = await send();
  let result = await readActionResult(response);
  let refreshedLocally = false;

  // 浏览器侧遇到 401（含 BFF 信封 error.status=401）时刷新令牌并重试一次
  if (
    typeof window !== "undefined" &&
    isUnauthorizedResult(response, result)
  ) {
    const refreshed = await refreshAccessToken();
    if (refreshed) {
      refreshedLocally = true;
      response = await send();
      result = await readActionResult(response);
    }
  }

  if (typeof window !== "undefined" && !refreshedLocally) {
    // 服务端 Route Handler 在本次请求内完成续期时带响应标记，浏览器端据此刷新菜单
    notifySessionRefreshedIfMarked(response);
  }

  if (!result || typeof result !== "object" || typeof result.ok !== "boolean") {
    throw new ApiError(`请求失败 (${response.status})`, response.status);
  }
  if (!result.ok) {
    throw deserializeApiError(result.error);
  }
  return result.value;
}

/**
 * 为某个 API scope 生成客户端代理对象。
 * 浏览器与服务端均通过 HTTP 走 `/api/bff/{scope}/{method}` → Route Handler，
 * 保持同一套拦截逻辑。
 */
export function createServerApiClient<T extends object>(scope: string): T {
  return new Proxy({} as T, {
    get(_target, property) {
      if (typeof property !== "string") return undefined;
      return async (...args: unknown[]) => {
        return callServerApi(scope, property, args);
      };
    },
  });
}
