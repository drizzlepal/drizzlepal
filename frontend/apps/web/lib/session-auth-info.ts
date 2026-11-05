// Browser-side access to the current user's auth info (roles/permissions/
// action-level resource codes) via the /api/session/info route. Used by
// auth-context to hydrate role/permission/resource ids without needing the
// admin users.page permission (which the old fetchUsers + fetchAllRoles fallback
// depended on).

import type { SessionAuthInfo } from "@workspace/domains-auth/domain";

const SESSION_INFO_TIMEOUT_MS = 5000;

export async function fetchSessionAuthInfo(): Promise<SessionAuthInfo | null> {
  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), SESSION_INFO_TIMEOUT_MS);
  try {
    const res = await fetch("/api/session/info", {
      signal: controller.signal,
      // 会话探测不需要缓存，始终取最新登录态
      cache: "no-store",
    });
    if (!res.ok) return null;
    const json = (await res.json()) as {
      success?: boolean;
      data?: SessionAuthInfo;
      message?: string;
    };
    return json.success ? (json.data ?? null) : null;
  } catch {
    return null;
  } finally {
    clearTimeout(timer);
  }
}
