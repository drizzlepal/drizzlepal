"use client";

import * as React from "react";
import { usePathname, useRouter } from "next/navigation";
import {
  Boxes,
  ChevronDown,
  KeyRound,
  LayoutGrid,
  LogOut,
  Palette,
  Settings2,
  Shield,
  Users,
} from "lucide-react";
import {
  PageLayout,
  PageLayoutBody,
  PageLayoutHeader,
} from "@workspace/ui/components/page-layout";
import { Button } from "@workspace/ui/components/button";
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuLabel,
  DropdownMenuSeparator,
  DropdownMenuTrigger,
} from "@workspace/ui/components/dropdown-menu";
import { NavBar, type NavBarItem } from "@workspace/ui/components/navbar";
import { SidebarNav, type NavItem } from "@workspace/ui/components/SidebarNav";
import { ThemeToggle } from "@workspace/ui/components/theme-toggle";
import { hasAuthCenterAccess, useAuth } from "@/components/auth-context";
import { AppearanceSettingsDrawer } from "@/components/appearance-settings-drawer";
import { SystemSettingsDrawer } from "@/components/system-settings-drawer";
import { PageTransition } from "@/components/page-transition";
import {
  fetchCurrentUserSetting,
  fetchEffectiveSetting,
  fetchSystemSetting,
} from "@/lib/settings-api";

const AUTH_NAV_ITEMS: NavItem[] = [
  { key: "users", label: "用户管理", icon: Users, href: "/auth/users" },
  { key: "roles", label: "角色管理", icon: Shield, href: "/auth/roles" },
  { key: "permissions", label: "权限管理", icon: KeyRound, href: "/auth/permissions" },
  { key: "resources", label: "资源管理", icon: Boxes, href: "/auth/resources" },
  { key: "organizations", label: "组织管理", icon: Boxes, href: "/auth/organizations" },
  { key: "data-permission-policies", label: "数据权限", icon: Boxes, href: "/auth/data-permission-policies" },
];

const TOP_NAV_ITEMS: NavBarItem[] = [
  { id: "auth", label: "认证中心", href: "/auth" },
  { id: "schedules", label: "日程管理", href: "/schedules" },
  { id: "contents", label: "内容管理", href: "/contents" },
  { id: "tags", label: "标签", href: "/tags" },
];

export function DashboardShell({ children }: { children: React.ReactNode }) {
  const router = useRouter();
  const pathname = usePathname();
  const { user, hydrated, logout, logoutAllSessions } = useAuth();
  const canAccessAuth = hasAuthCenterAccess(user);
  const [appearanceDrawerOpen, setAppearanceDrawerOpen] = React.useState(false);
  const [systemSettingsDrawerOpen, setSystemSettingsDrawerOpen] = React.useState(false);
  const [initialSystemSettings, setInitialSystemSettings] = React.useState<{
    key: string;
    userSetting: Awaited<ReturnType<typeof fetchCurrentUserSetting>> | null;
    systemSetting: Awaited<ReturnType<typeof fetchSystemSetting>> | null;
    effectiveSetting: Awaited<ReturnType<typeof fetchEffectiveSetting>> | null;
  }>({
    key: "dashboard.layout",
    userSetting: null,
    systemSetting: null,
    effectiveSetting: null,
  });

  const handleLogout = React.useCallback(async () => {
    await logout();
    router.replace("/");
  }, [logout, router]);

  const handleLogoutAll = React.useCallback(async () => {
    await logoutAllSessions();
    router.replace("/");
  }, [logoutAllSessions, router]);

  const openSystemSettingsDrawer = React.useCallback(async () => {
    const key = initialSystemSettings.key;
    const [userSetting, systemSetting, effectiveSetting] = await Promise.all([
      fetchCurrentUserSetting(key).catch(() => null),
      fetchSystemSetting(key).catch(() => null),
      fetchEffectiveSetting(key).catch(() => null),
    ]);
    setInitialSystemSettings({ key, userSetting, systemSetting, effectiveSetting });
    setSystemSettingsDrawerOpen(true);
  }, [initialSystemSettings.key]);

  React.useEffect(() => {
    if (hydrated && !canAccessAuth) {
      router.replace("/");
    }
  }, [canAccessAuth, hydrated, router]);

  if (!hydrated || !canAccessAuth) {
    return null;
  }

  const isTagSection =
    pathname === "/tag-categories" ||
    pathname.startsWith("/tag-categories/") ||
    pathname === "/tags" ||
    pathname.startsWith("/tags/");

  const isScheduleSection =
    pathname === "/schedules" || pathname.startsWith("/schedules/");

  const isContentSection =
    pathname === "/contents" || pathname.startsWith("/contents/");

  const isStandaloneSection =
    isTagSection || isScheduleSection || isContentSection;

  const selectedKey = AUTH_NAV_ITEMS.find((item) => item.href === pathname)?.key ?? AUTH_NAV_ITEMS[0]?.key;
  const activeTopNavId = isTagSection
    ? "tags"
    : isScheduleSection
      ? "schedules"
      : isContentSection
        ? "contents"
        : "auth";
  const sidebarTitle = "认证管理后台";

  return (
    <PageLayout className="h-screen">
      <PageLayoutHeader inset={false} className="border-b-0">
        <NavBar
          items={TOP_NAV_ITEMS}
          activeId={activeTopNavId}
          onNavigate={(id) =>
            router.push(
              id === "auth"
                ? "/auth"
                : id === "schedules"
                  ? "/schedules"
                  : id === "contents"
                    ? "/contents"
                    : "/tags",
            )
          }
          brand={
            <div className="flex min-w-0 items-center gap-3">
              <LayoutGrid className="size-5 shrink-0" />
              <div className="min-w-0">
                <div className="truncate text-[0.9375rem] font-semibold tracking-[-0.02em]">
                  DrizzlePal
                </div>
              </div>
            </div>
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
                      <span className="text-sm font-medium">{user?.username ?? "当前用户"}</span>
                      <span className="text-xs font-normal text-muted-foreground">
                        系统级操作
                      </span>
                    </div>
                  </DropdownMenuLabel>
                  <DropdownMenuSeparator />
                  <DropdownMenuItem onSelect={() => setAppearanceDrawerOpen(true)}>
                    <Palette className="size-4" />
                    外观设置
                  </DropdownMenuItem>
                  <DropdownMenuItem
                    onSelect={(event) => {
                      event.preventDefault();
                      openSystemSettingsDrawer().catch(() => undefined);
                    }}
                  >
                    <Settings2 className="size-4" />
                    系统设置
                  </DropdownMenuItem>
                  <DropdownMenuItem onSelect={handleLogoutAll}>
                    <LogOut className="size-4" />
                    退出所有会话
                  </DropdownMenuItem>
                  <DropdownMenuItem variant="destructive" onSelect={handleLogout}>
                    <LogOut className="size-4" />
                    退出登录
                  </DropdownMenuItem>
                </DropdownMenuContent>
              </DropdownMenu>
            </>
          }
          className="h-16 shrink-0 rounded-none border-x-0 border-t-0 border-b border-border px-5 shadow-none"
        />
      </PageLayoutHeader>
      <PageLayoutBody>
        <AppearanceSettingsDrawer
          open={appearanceDrawerOpen}
          onOpenChange={setAppearanceDrawerOpen}
        />
        <SystemSettingsDrawer
          open={systemSettingsDrawerOpen}
          onOpenChange={setSystemSettingsDrawerOpen}
          initialKey={initialSystemSettings.key}
          userSetting={initialSystemSettings.userSetting}
          systemSetting={initialSystemSettings.systemSetting}
          effectiveSetting={initialSystemSettings.effectiveSetting}
        />
        {isStandaloneSection ? (
          <main className="h-full overflow-auto">
            <PageTransition>{children}</PageTransition>
          </main>
        ) : (
          <SidebarNav
            items={AUTH_NAV_ITEMS}
            selectedKey={selectedKey}
            onSelect={(item) => item.href && router.push(item.href)}
            brand={(collapsed) =>
              collapsed ? (
                <Shield className="size-4 shrink-0 text-primary" />
              ) : (
                <div className="flex min-w-0 items-center gap-2 text-sm font-medium tracking-[-0.01em]">
                  <Shield className="size-4 shrink-0 text-primary" />
                  <span className="truncate">{sidebarTitle}</span>
                </div>
              )
            }
          >
            <main className="h-full overflow-auto">
              <PageTransition>{children}</PageTransition>
            </main>
          </SidebarNav>
        )}
      </PageLayoutBody>
    </PageLayout>
  );
}
