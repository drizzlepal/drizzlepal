/**
 * 客户端侧 fetch 封装，在 401 时自动调用 /api/session/refresh 刷新访问令牌，
 * 刷新成功后用新令牌重试原请求，并广播会话续期事件供 AuthProvider 刷新菜单。
 *
 * 适用于浏览器端直接调用后端 API 的场景（不走 Next.js Server Action）。
 * 访问令牌与刷新令牌均存储在 httpOnly Cookie 中，浏览器会自动随同域请求发送。
 */

import {
  SESSION_REFRESHED_HEADER,
  notifySessionRefreshed,
} from "./session-events";

/** 刷新中状态锁，避免并发多次刷新 */
let refreshPromise: Promise<boolean> | null = null;

/**
 * 刷新访问令牌（single-flight）：并发调用共用同一次刷新请求。
 * 刷新成功时广播一次 session-refreshed 事件；失败返回 false。
 */
export async function refreshAccessToken(): Promise<boolean> {
  if (refreshPromise) return refreshPromise;
  refreshPromise = (async () => {
    try {
      // 走同源 Route Handler（浏览器 → proxy.ts → /api/session/refresh → 9005）
      const res = await fetch("/api/session/refresh", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        // 浏览器会自动携带 httpOnly 的 refresh token cookie
        credentials: "include",
      });
      if (!res.ok) return false;
      notifySessionRefreshed();
      return true;
    } catch {
      return false;
    } finally {
      refreshPromise = null;
    }
  })();
  return refreshPromise;
}

/** 若响应头标记本次请求在服务端发生过续期，通知 AuthProvider 刷新菜单。 */
export function notifySessionRefreshedIfMarked(response: Response): void {
  if (response.headers.get(SESSION_REFRESHED_HEADER) === "1") {
    notifySessionRefreshed();
  }
}

/**
 * 带自动 token 刷新的 fetch。
 * - 正常发送请求
 * - 收到 401 时，调用 /api/session/refresh 刷新访问令牌
 * - 刷新成功后用新令牌重试原请求一次
 * - 刷新失败或重试仍失败则返回响应，由调用方处理（如跳转登录页）
 */
export async function fetchWithAuthRefresh(
  url: string,
  init: RequestInit = {},
): Promise<Response> {
  let response = await fetch(url, { ...init, credentials: "include" });

  if (response.status === 401) {
    // 尝试刷新访问令牌；刷新失败时保留原始 401 响应
    const refreshed = await refreshAccessToken();
    if (refreshed) {
      // 用新令牌重试（httpOnly cookie 已由 /api/session/refresh 更新）
      response = await fetch(url, { ...init, credentials: "include" });
    }
  }

  notifySessionRefreshedIfMarked(response);
  return response;
}

/**
 * 带自动 token 刷新的 JSON fetch 封装。
 * 响应非 2xx 时抛出带 status 的 Error。
 */
export async function fetchJsonWithAuthRefresh<T>(
  url: string,
  init: RequestInit = {},
): Promise<T> {
  const response = await fetchWithAuthRefresh(url, init);

  if (!response.ok) {
    const text = await response.text().catch(() => "");
    let message = `请求失败 (${response.status})`;
    try {
      const json = JSON.parse(text);
      if (json && typeof json === "object" && typeof json.message === "string") {
        message = json.message;
      }
    } catch {
      // 非 JSON 响应，使用原文
      if (text) message = text;
    }
    const err = new Error(message) as Error & { status?: number };
    err.status = response.status;
    throw err;
  }

  const text = await response.text();
  if (!text) return undefined as T;
  return JSON.parse(text) as T;
}
