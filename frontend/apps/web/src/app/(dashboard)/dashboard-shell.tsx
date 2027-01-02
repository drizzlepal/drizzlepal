"use client";

import * as React from "react";
import { usePathname, useRouter } from "next/navigation";
import { ThemeProvider, useTheme } from "@workspace/ui/components/theme-provider";
import { Bell, Shield } from "lucide-react";
import { SidebarNav, type NavItem } from "@workspace/ui/components/SidebarNav";
import { Badge } from "@workspace/ui/components/badge";
import { hasAuthCenterAccess, useAuth } from "@/components/auth-context";
import { PageTransition } from "@/components/page-transition";
import { fetchUnreadCount } from "@/lib/client/apis/message-api";
import { AuthGuard } from "@/components/auth-guard";
import { getVisibleAuthCenterNavItems } from "@/lib/models/auth-nav";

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
    ...getVisibleAuthCenterNavItems(user?.resourceIds),
    ...(isGuest ? [] : PERSONAL_NAV_ITEMS),
  ];

  const isTagSection =
    pathname === "/tag-categories" ||
    pathname.startsWith("/tag-categories/") ||
    pathname === "/tags" ||
    pathname.startsWith("/tags/");

  const isScheduleSection = pathname === "/schedules" || pathname.startsWith("/schedules/");

  const isContentSection = pathname === "/contents" || pathname.startsWith("/contents/");

  const isMedgoSection = pathname === "/medgo" || pathname.startsWith("/medgo/");

  const isAgenticSection = pathname === "/agentic" || pathname.startsWith("/agentic/");

  const isToolSection = pathname === "/tools" || pathname.startsWith("/tools/");

  const isResumeSection = pathname === "/resumes" || pathname.startsWith("/resumes/");

  const isStandaloneSection =
    isTagSection ||
    isScheduleSection ||
    isContentSection ||
    isMedgoSection ||
    isAgenticSection ||
    isToolSection ||
    isResumeSection;

  const selectedKey =
    visibleNavItems.find((item) => item.href === pathname)?.key ?? visibleNavItems[0]?.key;
  const sidebarTitle = "认证管理后台";

  return (
    <AuthGuard>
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
    </AuthGuard>
  );
}