"use client";

import * as React from "react";
import Link from "next/link";
import { usePathname, useRouter } from "next/navigation";
import { ChevronDown, LogIn, LogOut, Palette, Settings2, UserRound } from "lucide-react";
import { NavBar, type NavBarItem } from "@workspace/ui/components/navbar";
import { Button } from "@workspace/ui/components/button";
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuGroup,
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
import dynamic from "next/dynamic";
import type { ComponentType } from "react";

/**
 * 两个抽屉只有用户点开时才用得到，但各自的依赖树极重：
 * 外观设置 → ComponentShowcase → react-live 编译器 + 全套 UI/业务组件；
 * 系统设置 → 设置 CRUD + 标签树。静态 import 会把这两棵树塞进每一页的首屏 JS，
 * 文章页这种纯阅读路由白白背上几百 KB。改成按需加载，首次打开时再取。
 */
const AppearanceSettingsDrawer = dynamic(
  () =>
    import("@/components/appearance-settings-drawer").then(
      (mod) => mod.AppearanceSettingsDrawer,
    ),
  { ssr: false },
) as ComponentType<{ open: boolean; onOpenChange: (open: boolean) => void }>;

const SystemSettingsDrawer = dynamic(
  () =>
    import("@/components/system-settings-drawer").then(
      (mod) => mod.SystemSettingsDrawer,
    ),
  { ssr: false },
) as ComponentType<{ open: boolean; onOpenChange: (open: boolean) => void }>;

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
  const { user, logout, logoutAllSessions } = useAuth();
  const { appearance } = useAppearance();
  const branding = resolveBranding(appearance);
  // 菜单可见性由资源码决定：public 项（无限画布）始终可见，其余入口只有拿到
  // 对应 menu.* 才渲染。未登录时后端的 /auth/info 会返回「匿名访客」主体的
  // 资源码，因此游客也能看到授予匿名角色的菜单，与后端鉴权保持同一份资源码。
  const visibleNavItems = React.useMemo(
    () => filterTopNavItems(TOP_NAV_ITEMS, user?.resourceIds),
    [user],
  );
  const isGuest = !user || user.anonymous === true;
  // 顶部条宽度不足时被 NavBar 收起的导航项 id，渲染到登录下拉里
  const [overflowedIds, setOverflowedIds] = React.useState<string[]>([]);

  const handleOverflowChange = React.useCallback((ids: string[]) => {
    setOverflowedIds(ids);
  }, []);

  const overflowedNavItems = React.useMemo(
    () => visibleNavItems.filter((item) => overflowedIds.includes(item.id)),
    [visibleNavItems, overflowedIds],
  );

  const handleOverflowItemClick = React.useCallback(
    (item: NavBarItem) => {
      if (item.href) router.push(item.href);
    },
    [router],
  );

  const [appearanceDrawerOpen, setAppearanceDrawerOpen] = React.useState(false);
  const [systemSettingsDrawerOpen, setSystemSettingsDrawerOpen] =
    React.useState(false);
  // 首次打开过一次后常驻挂载：vaul 的关闭动画依赖组件仍在树里，
  // 关掉就卸载会丢掉滑出动画。
  const [appearanceDrawerMounted, setAppearanceDrawerMounted] =
    React.useState(false);
  const [systemSettingsDrawerMounted, setSystemSettingsDrawerMounted] =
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
        onOverflowChange={handleOverflowChange}
        brand={
          <Link href="/" className="flex min-w-0 items-center gap-3">
            {/* 品牌图标：外观设置可配置（branding.icons.svg），正方形 1:1 自动缩放。
                链接里紧邻品牌文字，图标是装饰性的 → 空 alt，避免读屏把站名念两遍。 */}
            {/* eslint-disable-next-line @next/next/no-img-element */}
            <img
              src={branding.icons.svg}
              alt=""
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
                {overflowedNavItems.length > 0 && (
                  <DropdownMenuGroup>
                    {overflowedNavItems.map((item) => {
                      const isActive = resolveActiveId(pathname) === item.id;
                      return (
                        <DropdownMenuItem
                          key={item.id}
                          onSelect={() => handleOverflowItemClick(item)}
                          className={isActive ? "bg-accent text-accent-foreground" : undefined}
                        >
                          {item.icon ? <item.icon className="size-4 shrink-0" /> : null}
                          {item.label}
                        </DropdownMenuItem>
                      );
                    })}
                  </DropdownMenuGroup>
                )}
                <DropdownMenuSeparator />
                {isGuest ? (
                  <>
                    <DropdownMenuItem onSelect={() => router.push("/login")}>
                      <LogIn className="size-4" />
                      登录
                    </DropdownMenuItem>
                    {/* 匿名访客不提供外观设置：外观保存到账号设置（后端），访客没有可持久化的账号 */}
                  </>
                ) : (
                  <>
                    <DropdownMenuItem onSelect={() => router.push("/profile")}>
                      <UserRound className="size-4" />
                      个人中心
                    </DropdownMenuItem>
                    <DropdownMenuItem
                      onSelect={() => {
                        setAppearanceDrawerMounted(true);
                        setAppearanceDrawerOpen(true);
                      }}
                    >
                      <Palette className="size-4" />
                      外观设置
                    </DropdownMenuItem>
                    <DropdownMenuItem
                      onSelect={() => {
                        setSystemSettingsDrawerMounted(true);
                        setSystemSettingsDrawerOpen(true);
                      }}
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
      {appearanceDrawerMounted ? (
        <AppearanceSettingsDrawer
          open={appearanceDrawerOpen}
          onOpenChange={setAppearanceDrawerOpen}
        />
      ) : null}
      {systemSettingsDrawerMounted ? (
        <SystemSettingsDrawer
          open={systemSettingsDrawerOpen}
          onOpenChange={setSystemSettingsDrawerOpen}
        />
      ) : null}
    </>
  );
}
