"use client";

import * as React from "react";
import type { AuthUser } from "@workspace/domains-auth/domain";
import { useAuth } from "@/components/auth-context";

/**
 * 按动作级资源码判断当前用户是否拥有访问权。
 * 菜单用 menu.*，页面按钮用 button.*。
 * 兼容旧会话：resourceIds 为 undefined（本地无资源信息）时视为放行，
 * 避免把尚未重新登录的用户锁在已有功能之外。
 */
export function hasResourceAccess(user: AuthUser | null, resourceId: string): boolean {
  if (!user) return false;
  if (user.resourceIds === undefined) return true;
  return user.resourceIds.includes(resourceId);
}

export function useHasResource(resourceId?: string): boolean {
  const { user } = useAuth();
  if (!resourceId) return true;
  return hasResourceAccess(user, resourceId);
}

/** 返回稳定的资源码判定函数，供非 Hook 上下文（如公共业务组件回调）按需判断权限。 */
export function useResourceChecker(): (resourceId?: string) => boolean {
  const { user } = useAuth();
  return React.useCallback(
    (resourceId?: string) => {
      if (!resourceId) return true;
      return hasResourceAccess(user, resourceId);
    },
    [user],
  );
}

/**
 * 权限包裹组件：仅当当前用户具备指定动作级资源码时渲染 children。
 */
export function Permission({
  resource,
  children,
}: {
  resource: string;
  children: React.ReactNode;
}) {
  const allowed = useHasResource(resource);
  if (!allowed) return null;
  return <>{children}</>;
}