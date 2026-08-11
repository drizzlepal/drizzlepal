// Server-side fetch helper: reads the httpOnly access token from cookies and
// calls the backend gateway directly (mirrors next.config.mjs rewrites).

import { getAccessToken } from "./session";
import { ApiError } from "@/lib/errors";

const BACKEND_BASE =
  process.env.GATEWAY_BASE_URL ||
  process.env.NEXT_PUBLIC_GATEWAY_BASE_URL ||
  "http://127.0.0.1:8088";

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
  return `${BACKEND_BASE}${path}`;
}

export interface ServerFetchOptions extends RequestInit {
  token?: string | null;
  timeoutMs?: number;
}

export async function serverFetch<T>(
  path: string,
  options: ServerFetchOptions = {},
): Promise<T> {
  const { token, timeoutMs = 15000, ...init } = options;
  const resolvedToken = token === undefined ? await getAccessToken() : token;

  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), timeoutMs);

  try {
    const response = await fetch(resolveBackendUrl(path), {
      ...init,
      signal: controller.signal,
      headers: {
        "Content-Type": "application/json",
        ...(resolvedToken ? { Authorization: `Bearer ${resolvedToken}` } : {}),
        ...init.headers,
      },
      cache: "no-store",
    });

    const text = await response.text();
    const data = text ? safeJsonParse(text) : null;

    if (!response.ok) {
      throw new ApiError(
        (data as { message?: string } | null)?.message || `请求失败 (${response.status})`,
        response.status,
      );
    }

    if (data && typeof data === "object" && "success" in data) {
      const body = data as { success: boolean; data?: unknown; message?: string };
      if (body.success === false) {
        throw new ApiError(body.message || "请求失败");
      }
      if ("data" in body) return body.data as T;
    }

    return data as T;
  } finally {
    clearTimeout(timer);
  }
}

export function toQueryString(
  params: Record<string, string | number | undefined | null>,
): string {
  const searchParams = new URLSearchParams();
  Object.entries(params).forEach(([key, value]) => {
    if (value !== undefined && value !== null && value !== "") {
      searchParams.set(key, String(value));
    }
  });
  const query = searchParams.toString();
  return query ? `?${query}` : "";
}

function safeJsonParse(text: string): unknown {
  try {
    return JSON.parse(text);
  } catch {
    return null;
  }
}
