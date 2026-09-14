// Browser-side access to the current user's auth info (roles/permissions/
// action-level resource codes) via the /api/session/info route. Used by
// auth-context to hydrate role/permission/resource ids without needing the
// admin users.page permission (which the old fetchUsers + fetchAllRoles fallback
// depended on).

import type { SessionAuthInfo } from "@workspace/domains-auth/domain";

export async function fetchSessionAuthInfo(): Promise<SessionAuthInfo | null> {
  try {
    const res = await fetch("/api/session/info");
    if (!res.ok) return null;
    const json = (await res.json()) as {
      success?: boolean;
      data?: SessionAuthInfo;
      message?: string;
    };
    return json.success ? (json.data ?? null) : null;
  } catch {
    return null;
  }
}