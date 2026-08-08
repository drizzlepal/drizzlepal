"use client";

import * as React from "react";
import type { AuthUser } from "@/lib/models";
import { fetchAllRoles, fetchUsers } from "@/lib/admin-api";
import {
  clearStoredAuth,
  getStoredAccessToken,
  getStoredRefreshToken,
  login as apiLogin,
  logout as apiLogout,
  refresh as apiRefresh,
  storeTokens,
  AUTH_USER_KEY,
} from "@/lib/auth-api";

interface AuthContextValue {
  user: AuthUser | null;
  token: string | null;
  hydrated: boolean;
  login: (username: string, password: string) => Promise<AuthUser>;
  logout: () => Promise<void>;
  refreshAccessToken: () => Promise<string>;
}

const AuthContext = React.createContext<AuthContextValue | undefined>(undefined);

function persistUser(user: AuthUser | null) {
  if (typeof window === "undefined") return;
  if (!user) {
    sessionStorage.removeItem(AUTH_USER_KEY);
    return;
  }
  sessionStorage.setItem(AUTH_USER_KEY, JSON.stringify(user));
}

async function hydrateUserAccess(user: AuthUser): Promise<AuthUser> {
  try {
    const [usersPage, roles] = await Promise.all([
      fetchUsers({ page: 1, size: 100, keyword: user.username }),
      fetchAllRoles(),
    ]);

    const matchedUser =
      usersPage.records.find((item) => item.id === user.userId) ??
      usersPage.records.find((item) => item.username === user.username);

    if (!matchedUser) return user;

    const permissionIds = Array.from(
      new Set(
        (matchedUser.roleIds ?? []).flatMap(
          (roleId) => roles.find((role) => role.id === roleId)?.permissionIds ?? [],
        ),
      ),
    );

    return {
      ...user,
      roleIds: matchedUser.roleIds ?? [],
      permissionIds,
    };
  } catch {
    return user;
  }
}

export function hasAuthCenterAccess(user: AuthUser | null) {
  if (!user) return false;
  return Boolean((user.permissionIds?.length ?? 0) > 0 || (user.roleIds?.length ?? 0) > 0);
}

function readStoredUser(): AuthUser | null {
  if (typeof window === "undefined") return null;
  try {
    const raw = sessionStorage.getItem(AUTH_USER_KEY);
    if (!raw) return null;
    return JSON.parse(raw) as AuthUser;
  } catch {
    return null;
  }
}

export function AuthProvider({ children }: { children: React.ReactNode }) {
  const [user, setUser] = React.useState<AuthUser | null>(null);
  const [token, setToken] = React.useState<string | null>(null);
  const [hydrated, setHydrated] = React.useState(false);

  React.useEffect(() => {
    const storedToken = getStoredAccessToken();
    if (storedToken) {
      const storedUser = readStoredUser();

      setToken(storedToken);
      setUser(storedUser);

      if (storedUser && !storedUser.roleIds && !storedUser.permissionIds) {
        hydrateUserAccess(storedUser).then((nextUser) => {
          setUser(nextUser);
          persistUser(nextUser);
        });
      }
    }
    setHydrated(true);
  }, []);

  const login = React.useCallback(async (username: string, password: string) => {
    const authToken = await apiLogin({ username, password });
    storeTokens(authToken);
    const baseUser: AuthUser = { userId: authToken.userId, username };
    const nextUser = await hydrateUserAccess(baseUser);

    persistUser(nextUser);
    setUser(nextUser);
    setToken(authToken.accessToken);
    return nextUser;
  }, []);

  const logout = React.useCallback(async () => {
    try {
      await apiLogout();
    } catch {
      // ignore backend logout failures - local session is cleared regardless
    } finally {
      clearStoredAuth();
      setUser(null);
      setToken(null);
    }
  }, []);

  const refreshAccessToken = React.useCallback(async () => {
    const refreshToken = getStoredRefreshToken();
    if (!refreshToken) {
      throw new Error("No refresh token available");
    }
    const authToken = await apiRefresh(refreshToken);
    storeTokens(authToken);
    setToken(authToken.accessToken);
    return authToken.accessToken;
  }, []);

  const value = React.useMemo(
    () => ({ user, token, hydrated, login, logout, refreshAccessToken }),
    [user, token, hydrated, login, logout, refreshAccessToken],
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth(): AuthContextValue {
  const context = React.useContext(AuthContext);
  if (!context) {
    throw new Error("useAuth must be used within an AuthProvider");
  }
  return context;
}
