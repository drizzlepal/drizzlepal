// Auth API module - login / refresh / logout against backend /api/auth

import type { AuthToken, LoginParams } from "./models";
import { axiosClient } from "./client";

// ============ Token storage ============

export const AUTH_TOKEN_KEY = "authToken";
export const REFRESH_TOKEN_KEY = "refreshToken";
export const AUTH_USER_KEY = "auth_user";

export function getStoredAccessToken(): string | null {
  if (typeof window === "undefined") return null;
  return localStorage.getItem(AUTH_TOKEN_KEY);
}

export function getStoredRefreshToken(): string | null {
  if (typeof window === "undefined") return null;
  return localStorage.getItem(REFRESH_TOKEN_KEY);
}

export function storeTokens(token: AuthToken): void {
  if (typeof window === "undefined") return;
  localStorage.setItem(AUTH_TOKEN_KEY, token.accessToken);
  if (token.refreshToken) {
    localStorage.setItem(REFRESH_TOKEN_KEY, token.refreshToken);
  }
}

export function clearStoredAuth(): void {
  if (typeof window === "undefined") return;
  localStorage.removeItem(AUTH_TOKEN_KEY);
  localStorage.removeItem(REFRESH_TOKEN_KEY);
  sessionStorage.removeItem(AUTH_USER_KEY);
}

// ============ Auth API ============

export async function login(params: LoginParams): Promise<AuthToken> {
  const response = await axiosClient.post<AuthToken>("/auth/login", params);
  return response.data;
}

export async function refresh(refreshToken: string): Promise<AuthToken> {
  const response = await axiosClient.post<AuthToken>("/auth/refresh", {
    refreshToken,
  });
  return response.data;
}

export async function logout(): Promise<void> {
  await axiosClient.post("/auth/logout");
}

export async function logoutAll(): Promise<void> {
  await axiosClient.post("/auth/logout-all");
}
