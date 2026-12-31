"use client";

import * as React from "react";
import { usePathname, useRouter } from "next/navigation";
import { useAuth } from "@/components/auth-context";
import { hasAuthCenterAccess } from "@/components/auth-context";

/**
 * 路由级鉴权守卫：在路由变化时检查权限
 * - 会话过期 (user === null) -> 跳转 /login?reason=expired
 * - 已登录但无管理后台权限 -> 跳转首页 /
 * - 正常情况 -> 渲染 children
 */
export function AuthGuard({ children }: { children: React.ReactNode }) {
  const router = useRouter();
  const pathname = usePathname();
  const { user, hydrated } = useAuth();
  const canAccessAuth = hasAuthCenterAccess(user);
  const isContentDetail = /^\/contents\/[^/]+$/.test(pathname);

  // 静态页面不需要鉴权
  const isPublicPath = [
    "/",
    "/login",
    "/register",
    "/blog",
    "/article",
    "/share",
  ].some((p) => pathname === p || pathname.startsWith(p + "/"));

  React.useEffect(() => {
    if (!hydrated || isPublicPath) return;

    // 会话过期：user 为 null 且非匿名路径
    if (!user) {
      router.replace("/login?reason=expired");
      return;
    }

    // 已登录但无管理后台权限
    if (!canAccessAuth && !isContentDetail) {
      router.replace("/");
      return;
    }
  }, [hydrated, user, canAccessAuth, isContentDetail, isPublicPath, pathname, router]);

  // 鉴权未通过时不渲染内容，等待重定向
  if (!hydrated || isPublicPath) {
    return <>{children}</>;
  }

  if (!user || (!canAccessAuth && !isContentDetail)) {
    return null;
  }

  return <>{children}</>;
}