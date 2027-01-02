"use client";

import * as React from "react";
import { usePathname } from "next/navigation";
import { ANONYMOUS_USER_ID, type AuthUser } from "@workspace/domains-auth/domain";
import { fetchSessionAuthInfo } from "@/lib/client/session-auth-info";
import { SESSION_REFRESHED_EVENT } from "@/lib/client/session-events";
import { getDeviceFingerprint } from "@/lib/client/device-fingerprint";
import { clearPublicKeyCache, encryptPassword } from "@workspace/commons/crypto";

interface AuthContextValue {
  user: AuthUser | null;
  hydrated: boolean;
  login: (identifier: string, password: string) => Promise<AuthUser>;
  logout: () => Promise<void>;
  logoutAllSessions: () => Promise<void>;
}

const AuthContext = React.createContext<AuthContextValue | undefined>(undefined);

/** 客户端在接口返回认证失效时广播的事件名。 */
export const SESSION_EXPIRED_EVENT = "drizzlepal:session-expired";

/**
 * 通知 AuthProvider 当前登录已失效：立即把菜单切到未登录态并重新拉取会话。
 * 供捕获到 isAuthError() 的客户端组件在跳转登录页前调用。
 */
export function notifySessionExpired() {
  if (typeof window === "undefined") return;
  window.dispatchEvent(new Event(SESSION_EXPIRED_EVENT));
}

function mapSessionAuthInfoToUser(info: {
  userId: string;
  username: string;
  roleIds?: string[];
  permissionIds?: string[];
  resourceIds?: string[];
}): AuthUser {
  return {
    userId: info.userId,
    username: info.username,
    roleIds: info.roleIds,
    permissionIds: info.permissionIds,
    resourceIds: info.resourceIds,
    anonymous: info.userId === ANONYMOUS_USER_ID,
  };
}

export function hasAuthCenterAccess(user: AuthUser | null) {
  if (!user) return false;
  return Boolean((user.permissionIds?.length ?? 0) > 0 || (user.roleIds?.length ?? 0) > 0);
}

/** 判断用户是否拥有某资源码（菜单/按钮/接口权限） */
export function hasResourceAccess(user: AuthUser | null, resourceId: string): boolean {
  if (!user || !resourceId) return false;
  return user.resourceIds?.includes(resourceId) ?? false;
}

export function AuthProvider({ children }: { children: React.ReactNode }) {
  const [user, setUser] = React.useState<AuthUser | null>(null);
  const [hydrated, setHydrated] = React.useState(false);
  const pathname = usePathname();
  const refreshSeqRef = React.useRef(0);
  const previousPathnameRef = React.useRef<string | null>(null);

  /**
   * 从服务端会话（/api/session/info）恢复用户信息。
   * 该端点由服务端从 httpOnly Cookie 读取 access token 并调用后端 /api/auth/info，
   * 因此客户端无需持有 token，也不依赖 sessionStorage。
   * 用请求序号避免旧响应覆盖较新的登录态/权限结果。
   */
  const refreshUser = React.useCallback(async () => {
    const seq = ++refreshSeqRef.current;
    try {
      const info = await fetchSessionAuthInfo();
      if (seq !== refreshSeqRef.current) return;
      if (info) {
        setUser(mapSessionAuthInfoToUser(info));
      } else {
        setUser(null);
      }
    } catch {
      if (seq === refreshSeqRef.current) {
        setUser(null);
      }
    }
  }, []);

  /** 首次挂载时延迟恢复会话，避免 /api/session.info 的 401 请求阻塞首屏渲染 */
  React.useEffect(() => {
    const timer = setTimeout(() => {
      void refreshUser().finally(() => setHydrated(true));
    }, 100);
    return () => clearTimeout(timer);
  }, [refreshUser]);

  /**
   * 会话状态同步：
   * - 收到登录失效事件时立即清空 user（菜单立即变游客）并重新拉取匿名会话；
   * - 标签页重新可见/获得焦点以及定时轮询时重新校验，避免长期停留页面后
   *   令牌过期菜单仍停留在已登录状态。
   */
  React.useEffect(() => {
    const handleSessionExpired = () => {
      setUser(null);
      void refreshUser();
    };

    const handleSessionRefreshed = () => {
      // 令牌自动续期成功后立即拉取最新认证信息，菜单无需等待轮询或手动刷新
      void refreshUser();
    };

    const handleFocus = () => {
      if (document.visibilityState === "visible") {
        void refreshUser();
      }
    };

    const handleVisibilityChange = () => {
      if (document.visibilityState === "visible") {
        void refreshUser();
      }
    };

    const timer = window.setInterval(() => {
      if (document.visibilityState === "visible") {
        void refreshUser();
      }
    }, 60_000);

    window.addEventListener(SESSION_EXPIRED_EVENT, handleSessionExpired);
    window.addEventListener(SESSION_REFRESHED_EVENT, handleSessionRefreshed);
    window.addEventListener("focus", handleFocus);
    document.addEventListener("visibilitychange", handleVisibilityChange);
    return () => {
      window.clearInterval(timer);
      window.removeEventListener(SESSION_EXPIRED_EVENT, handleSessionExpired);
      window.removeEventListener(SESSION_REFRESHED_EVENT, handleSessionRefreshed);
      window.removeEventListener("focus", handleFocus);
      document.removeEventListener("visibilitychange", handleVisibilityChange);
    };
  }, [refreshUser]);

  /**
   * 客户端路由切换时重新拉取认证信息：proxy.ts 可能在本次导航中完成了
   * 令牌续期，重新获取可立即用最新权限刷新菜单。
   */
  React.useEffect(() => {
    if (previousPathnameRef.current === null) {
      previousPathnameRef.current = pathname;
      return;
    }
    if (previousPathnameRef.current === pathname) return;
    previousPathnameRef.current = pathname;
    void refreshUser();
  }, [pathname, refreshUser]);

  /**
   * 登录：在客户端生成浏览器指纹，随登录请求一并发给服务端。
   * 服务端将指纹作为设备标识写入 httpOnly Cookie，并透传给后端做设备级审计。
   */
  const login = React.useCallback(async (identifier: string, password: string) => {
    const deviceFingerprint = await getDeviceFingerprint();

    // 加密密码；若后端重启导致密钥轮换，清缓存重试一次
    const sendLogin = async () => {
      const encryptedPassword = await encryptPassword(password);
      return fetch("/api/session/login", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ identifier, encryptedPassword, deviceFingerprint }),
      });
    };

    let res = await sendLogin();
    if (!res.ok) {
      const json = await res.json().catch(() => null);
      const message = (json as { message?: string })?.message || "";
      // 后端重启后 RSA 密钥对会轮换，旧公钥解密失败时表现为通用的内部错误
      if (message.includes("服务器内部错误") || message.includes("解密失败")) {
        clearPublicKeyCache();
        res = await sendLogin();
      } else {
        throw new Error(message || "用户名或密码错误");
      }
    }

    if (!res.ok) {
      const json = await res.json().catch(() => null);
      throw new Error((json as { message?: string })?.message || "用户名或密码错误");
    }

    const data = await res.json();
    const nextUser: AuthUser = {
      userId: data.userId,
      username: data.username,
    };
    setUser(nextUser);

    // 登录成功后再次同步服务端会话信息，填充角色/权限/资源码
    void fetchSessionAuthInfo().then((info) => {
      if (info) {
        setUser(mapSessionAuthInfoToUser(info));
      }
    });

    return nextUser;
  }, []);

  const logout = React.useCallback(async () => {
    try {
      await fetch("/api/session/logout", { method: "POST" });
    } catch {
      // ignore backend logout failures - local session is cleared regardless
    } finally {
      setUser(null);
    }
  }, []);

  const logoutAllSessions = React.useCallback(async () => {
    try {
      await fetch("/api/session/logout-all", { method: "POST" });
    } catch {
      // ignore backend failures - local session is cleared regardless
    } finally {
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
