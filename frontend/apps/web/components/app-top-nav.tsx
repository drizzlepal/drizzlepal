"use client";

import * as React from "react";
import Link from "next/link";
import { usePathname, useRouter } from "next/navigation";
import { ChevronDown, LogIn, LogOut, Palette, Settings2, UserRound } from "lucide-react";
import { NavBar } from "@workspace/ui/components/navbar";
import { Button } from "@workspace/ui/components/button";
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuLabel,
  DropdownMenuSeparator,
  DropdownMenuTrigger,
} from "@workspace/ui/components/dropdown-menu";
import { ThemeToggle } from "@workspace/ui/components/theme-toggle";
import { useAuth } from "@/components/auth-context";
import { TOP_NAV_ITEMS, filterTopNavItems } from "@/lib/top-nav";
import { useAppearance } from "@/components/appearance-provider";
import { resolveBranding } from "@/lib/appearance";
import { AppearanceSettingsDrawer } from "@/components/appearance-settings-drawer";
import { SystemSettingsDrawer } from "@/components/system-settings-drawer";

function resolveActiveId(pathname: string) {
  const matched = TOP_NAV_ITEMS.find(
    (item) => pathname === item.href || pathname.startsWith(`${item.href}/`),
  );
  if (matched) return matched.id;
  if (
    pathname === "/tag-categories" ||
    pathname.startsWith("/tag-categories/")
  ) {
    return "tags";
  }
  if (pathname === "/" || pathname.startsWith("/blog/")) {
    return "";
  }
  return "auth";
}

/**
 * 全局顶部导航：唯一菜单源，随登录状态响应式刷新。
 * 未登录只显示“登录”入口；登录后只展示当前用户拿到 menu.* 资源码的项。
 */
export function AppTopNav() {
  const router = useRouter();
  const pathname = usePathname();
  const { user, hydrated, logout, logoutAllSessions } = useAuth();
  const { appearance } = useAppearance();
  const branding = resolveBranding(appearance);
  // 菜单可见性由资源码决定：只有拿到对应 menu.* 才渲染该入口。
  // 未登录时后端的 /auth/info 会返回「匿名访客」主体的资源码，因此游客也能
  // 看到授予匿名角色的菜单，与后端鉴权保持同一份资源码。
  const visibleNavItems = React.useMemo(
    () => (hydrated && user ? filterTopNavItems(TOP_NAV_ITEMS, user.resourceIds) : []),
    [hydrated, user],
  );
  const isGuest = !user || user.anonymous === true;
  const [appearanceDrawerOpen, setAppearanceDrawerOpen] = React.useState(false);
  const [systemSettingsDrawerOpen, setSystemSettingsDrawerOpen] =
    React.useState(false);

  const handleLogout = React.useCallback(async () => {
    await logout();
    router.replace("/");
  }, [logout, router]);

  const handleLogoutAll = React.useCallback(async () => {
    await logoutAllSessions();
    router.replace("/");
  }, [logoutAllSessions, router]);

  return (
    <>
      <NavBar
        items={visibleNavItems}
        activeId={resolveActiveId(pathname)}
        onNavigate={(id) => {
          const item = TOP_NAV_ITEMS.find((nav) => nav.id === id);
          if (item?.href) router.push(item.href);
        }}
        brand={
          <Link href="/" className="flex min-w-0 items-center gap-3">
            {/* 品牌图标：外观设置可配置（branding.icons.svg），正方形 1:1 自动缩放 */}
            {/* eslint-disable-next-line @next/next/no-img-element */}
            <img
              src={branding.icons.svg}
              alt={branding.title}
              width={20}
              height={20}
              className="size-5 shrink-0 object-contain"
            />
            <div className="min-w-0">
              <div className="truncate text-[0.9375rem] font-semibold tracking-[-0.02em]">
                {branding.title}
              </div>
            </div>
          </Link>
        }
        actions={
          <>
            <ThemeToggle />
            <DropdownMenu>
              <DropdownMenuTrigger asChild>
                <Button variant="outline" aria-label="用户菜单">
                  <Settings2 className="size-4" />
                  <ChevronDown className="size-4 text-muted-foreground" />
                </Button>
              </DropdownMenuTrigger>
              <DropdownMenuContent align="end" className="w-72 min-w-72">
                <DropdownMenuLabel className="px-2.5 py-2">
                  <div className="flex flex-col gap-1">
                    <span className="text-sm font-medium">
                      {isGuest ? "访客" : user?.username}
                    </span>
                    <span className="text-xs font-normal text-muted-foreground">
                      系统级操作
                    </span>
                  </div>
                </DropdownMenuLabel>
                <DropdownMenuSeparator />
                {isGuest ? (
                  <>
                    <DropdownMenuItem onSelect={() => router.push("/login")}>
                      <LogIn className="size-4" />
                      登录
                    </DropdownMenuItem>
                    <DropdownMenuItem
                      onSelect={() => setAppearanceDrawerOpen(true)}
                    >
                      <Palette className="size-4" />
                      外观设置
                    </DropdownMenuItem>
                  </>
                ) : (
                  <>
                    <DropdownMenuItem onSelect={() => router.push("/profile")}>
                      <UserRound className="size-4" />
                      个人中心
                    </DropdownMenuItem>
                    <DropdownMenuItem
                      onSelect={() => setAppearanceDrawerOpen(true)}
                    >
                      <Palette className="size-4" />
                      外观设置
                    </DropdownMenuItem>
                    <DropdownMenuItem
                      onSelect={() => setSystemSettingsDrawerOpen(true)}
                    >
                      <Settings2 className="size-4" />
                      系统设置
                    </DropdownMenuItem>
                    <DropdownMenuItem onSelect={handleLogoutAll}>
                      <LogOut className="size-4" />
                      退出所有会话
                    </DropdownMenuItem>
                    <DropdownMenuItem
                      variant="destructive"
                      onSelect={handleLogout}
                    >
                      <LogOut className="size-4" />
                      退出登录
                    </DropdownMenuItem>
                  </>
                )}
              </DropdownMenuContent>
            </DropdownMenu>
          </>
        }
        className="h-16 shrink-0 rounded-none px-5 shadow-none"
      />
      <AppearanceSettingsDrawer
        open={appearanceDrawerOpen}
        onOpenChange={setAppearanceDrawerOpen}
      />
      <SystemSettingsDrawer
        open={systemSettingsDrawerOpen}
        onOpenChange={setSystemSettingsDrawerOpen}
      />
    </>
  );
}
