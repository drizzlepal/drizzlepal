// Auth infrastructure - session use-cases (login / refresh / logout) through
// the frontend session routes. Access/refresh tokens live in httpOnly cookies
// and never touch localStorage; only the non-sensitive user profile is cached
// in sessionStorage.

import type { LoginParams } from "../domain";
import type { SessionUser } from "../application";

export const AUTH_USER_KEY = "auth_user";

const DEVICE_ID_KEY = "drizzlepal_device_id";

export function getOrCreateDeviceId(): string {
  if (typeof window === "undefined") return "";
  let deviceId = window.localStorage.getItem(DEVICE_ID_KEY);
  if (!deviceId) {
    deviceId = window.crypto?.randomUUID?.() ?? Math.random().toString(36).slice(2);
    window.localStorage.setItem(DEVICE_ID_KEY, deviceId);
  }
  return deviceId;
}

async function postJson<T>(url: string, body: unknown): Promise<T> {
  const response = await fetch(url, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(body ?? {}),
  });
  const data = await response.json().catch(() => null);
  if (!response.ok) {
    const message =
      (data as { message?: string } | null)?.message ?? "请求失败";
    throw new Error(message);
  }
  return data as T;
}

export async function login(params: LoginParams): Promise<SessionUser> {
  return postJson<SessionUser>("/api/session/login", params);
}

export async function refresh(): Promise<void> {
  await postJson("/api/session/refresh", {});
}

export async function logout(): Promise<void> {
  await postJson("/api/session/logout", {});
}

export async function logoutAllSessions(): Promise<void> {
  await postJson("/api/session/logout-all", {});
}

export type { LoginParams, SessionUser };
