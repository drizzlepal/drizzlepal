"use client";

import * as React from "react";
import { useRouter } from "next/navigation";
import { useAuth } from "@/components/auth-context";
import { resolveDefaultAuthCenterHref } from "@/lib/models/auth-nav";

/**
 * 认证中心默认入口 `/auth`：
 * 等待认证信息（含 `resourceIds`）加载完成后，按侧边栏顺序跳转到第一个
 * 有权限的认证中心子菜单；无任何可用子菜单时展示空态提示。
 */
export default function AuthCenterIndexPage() {
  const router = useRouter();
  const { user, hydrated } = useAuth();
  const permissionsReady =
    hydrated && user !== null && Array.isArray(user.resourceIds);
  const defaultHref = permissionsReady
    ? resolveDefaultAuthCenterHref(user.resourceIds)
    : null;
  const redirectedRef = React.useRef(false);

  React.useEffect(() => {
    if (!permissionsReady || !defaultHref || redirectedRef.current) return;
    redirectedRef.current = true;
    router.replace(defaultHref);
  }, [permissionsReady, defaultHref, router]);

  if (!permissionsReady || defaultHref) {
    return (
      <div
        className="flex h-full items-center justify-center"
        role="status"
        aria-live="polite"
      >
        <div className="size-6 animate-spin rounded-full border-2 border-border border-t-foreground/60" />
        <span className="sr-only">加载中...</span>
      </div>
    );
  }

  return (
    <div className="flex h-full items-center justify-center p-6">
      <div className="max-w-md text-center">
        <h2 className="text-lg font-semibold text-foreground">
          暂无可访问的认证中心菜单
        </h2>
        <p className="mt-2 text-sm text-muted-foreground">
          当前账号没有认证中心子菜单权限，请联系管理员分配对应角色或资源权限。
        </p>
      </div>
    </div>
  );
}
