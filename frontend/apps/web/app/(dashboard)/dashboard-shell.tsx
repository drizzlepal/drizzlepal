"use client";

import * as React from "react";
import { usePathname, useRouter } from "next/navigation";
import { ThemeProvider, useTheme } from "@workspace/ui/components/theme-provider";
import {
  Bell,
  Boxes,
  KeyRound,
  LayoutDashboard,
  ScrollText,
  Shield,
  Users,
} from "lucide-react";
import { SidebarNav, type NavItem } from "@workspace/ui/components/SidebarNav";
import { Badge } from "@workspace/ui/components/badge";
import { hasAuthCenterAccess, useAuth } from "@/components/auth-context";
import { hasResourceAccess } from "@/components/permission";
import { PageTransition } from "@/components/page-transition";
import { fetchUnreadCount } from "@/lib/message-api";

const AUTH_NAV_ITEMS: NavItem[] = [
  { key: "users", label: "用户管理", icon: Users, href: "/auth/users" },
  { key: "roles", label: "角色管理", icon: Shield, href: "/auth/roles" },
  {
    key: "permissions",
    label: "权限管理",
    icon: KeyRound,
    href: "/auth/permissions",
  },
  { key: "resources", label: "资源管理", icon: Boxes, href: "/auth/resources" },
  {
    key: "organizations",
    label: "组织管理",
    icon: Boxes,
    href: "/auth/organizations",
  },
  {
    key: "data-permission-policies",
    label: "数据权限",
    icon: Boxes,
    href: "/auth/data-permission-policies",
  },
  { key: "logs", label: "日志管理", icon: ScrollText, href: "/auth/logs" },
  {
    key: "overview",
    label: "站长大屏",
    icon: LayoutDashboard,
    href: "/overview",
  },
];

const AUTH_MENU_RESOURCES: Record<string, string> = {
  users: "menu.admin.users",
  roles: "menu.admin.roles",
  permissions: "menu.admin.permissions",
  resources: "menu.admin.resources",
  organizations: "menu.admin.organizations",
  "data-permission-policies": "menu.admin.data-permission-policies",
  logs: "menu.admin.logs",
  overview: "menu.admin.overview",
};

export function DashboardShell({ children }: { children: React.ReactNode }) {
  const router = useRouter();
  const pathname = usePathname();
  const { user, hydrated } = useAuth();
  const canAccessAuth = hasAuthCenterAccess(user);
  const isGuest = !user || user.anonymous === true;
  const isContentDetail = /^\/contents\/[^/]+$/.test(pathname);

  const [unreadCount, setUnreadCount] = React.useState(0);
  const [pollTimer, setPollTimer] = React.useState<ReturnType<typeof setInterval> | null>(null);

  const PERSONAL_NAV_ITEMS: NavItem[] = [
    {
      key: "messages",
      label: "消息中心",
      icon: ({ size }: { size?: number }) => (
        <div className="relative shrink-0">
          <Bell size={size} />
          {unreadCount > 0 && (
            <Badge
              variant="destructive"
              className="absolute -top-1 -right-1 flex h-4 w-4 items-center justify-center px-1 text-[0.6rem] font-medium"
            >
              {unreadCount > 9 ? "9+" : unreadCount}
            </Badge>
          )}
        </div>
      ),
      href: "/messages",
    },
  ];

  const refreshUnreadCount = React.useCallback(async () => {
    if (isGuest) {
      setUnreadCount(0);
      return;
    }
    try {
      const { count } = await fetchUnreadCount();
      setUnreadCount(count);
    } catch {
      // 静默忽略：未读数获取失败不应阻塞导航渲染
    }
  }, []);

  React.useEffect(() => {
    refreshUnreadCount();
    const timer = setInterval(refreshUnreadCount, 30_000);
    setPollTimer(timer);
    return () => {
      if (timer) clearInterval(timer);
    };
  }, [refreshUnreadCount]);

  React.useEffect(() => {
    const handleVisibility = () => {
      if (!pollTimer) return;
      if (document.visibilityState === "hidden") {
        clearInterval(pollTimer);
        setPollTimer(null);
      } else if (!pollTimer) {
        const timer = setInterval(refreshUnreadCount, 30_000);
        setPollTimer(timer);
        refreshUnreadCount();
      }
    };
    document.addEventListener("visibilitychange", handleVisibility);
    return () => document.removeEventListener("visibilitychange", handleVisibility);
  }, [pollTimer, refreshUnreadCount]);

  const visibleNavItems = [
    ...AUTH_NAV_ITEMS.filter((item) =>
      hasResourceAccess(user, AUTH_MENU_RESOURCES[item.key] ?? ""),
    ),
    ...(isGuest ? [] : PERSONAL_NAV_ITEMS),
  ];

  React.useEffect(() => {
    if (hydrated && !canAccessAuth && !isContentDetail) {
      router.replace("/");
    }
  }, [canAccessAuth, hydrated, isContentDetail, router]);

  if (!hydrated || (!canAccessAuth && !isContentDetail)) {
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

  const isMedgoSection =
    pathname === "/medgo" || pathname.startsWith("/medgo/");

  const isAgenticSection =
    pathname === "/agentic" || pathname.startsWith("/agentic/");

  const isToolSection = pathname === "/tools" || pathname.startsWith("/tools/");

  const isResumeSection =
    pathname === "/resumes" || pathname.startsWith("/resumes/");

  const isStandaloneSection =
    isTagSection ||
    isScheduleSection ||
    isContentSection ||
    isMedgoSection ||
    isAgenticSection ||
    isToolSection ||
    isResumeSection;

  const selectedKey =
    visibleNavItems.find((item) => item.href === pathname)?.key ??
    visibleNavItems[0]?.key;
  const sidebarTitle = "认证管理后台";

  return (
    <ThemeProvider defaultTheme="dark" enableSystem>
      <div className="flex-1">
        {isStandaloneSection ? (
          <main className="h-full overflow-auto">
            <PageTransition>{children}</PageTransition>
          </main>
        ) : (
          <SidebarNav
            items={visibleNavItems}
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
      </div>
    </ThemeProvider>
  );
}