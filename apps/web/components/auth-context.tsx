"use client";

import * as React from "react";
import type { AuthUser } from "@workspace/domains-auth/domain";
import { fetchAllRoles, fetchUsers } from "@/lib/admin-api";
import {
  AUTH_USER_KEY,
  getOrCreateDeviceId,
  login as apiLogin,
  logout as apiLogout,
  logoutAllSessions as apiLogoutAllSessions,
} from "@/lib/auth-api";

interface AuthContextValue {
  user: AuthUser | null;
  hydrated: boolean;
  login: (identifier: string, password: string) => Promise<AuthUser>;
  logout: () => Promise<void>;
  logoutAllSessions: () => Promise<void>;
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
  const [hydrated, setHydrated] = React.useState(false);

  React.useEffect(() => {
    const storedUser = readStoredUser();
    if (storedUser) {
      setUser(storedUser);
      if (!storedUser.roleIds && !storedUser.permissionIds) {
        hydrateUserAccess(storedUser).then((nextUser) => {
          setUser(nextUser);
          persistUser(nextUser);
        });
      }
    }
    setHydrated(true);
  }, []);

  const login = React.useCallback(async (identifier: string, password: string) => {
    const session = await apiLogin({
      identifier,
      password,
      deviceType: "WEB",
      deviceId: getOrCreateDeviceId(),
    });
    const baseUser: AuthUser = { userId: session.userId, username: identifier };
    const nextUser = await hydrateUserAccess(baseUser);

    persistUser(nextUser);
    setUser(nextUser);
    return nextUser;
  }, []);

  const logout = React.useCallback(async () => {
    try {
      await apiLogout();
    } catch {
      // ignore backend logout failures - local session is cleared regardless
    } finally {
      persistUser(null);
      setUser(null);
    }
  }, []);

  const logoutAllSessions = React.useCallback(async () => {
    try {
      await apiLogoutAllSessions();
    } catch {
      // ignore backend failures - local session is cleared regardless
    } finally {
      persistUser(null);
      setUser(null);
    }
  }, []);

  const value = React.useMemo(
    () => ({ user, hydrated, login, logout, logoutAllSessions }),
    [user, hydrated, login, logout, logoutAllSessions],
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
