"use client";

import * as React from "react";
import { usePathname, useRouter } from "next/navigation";
import {
  Bell,
  Boxes,
  KeyRound,
  ScrollText,
  Shield,
  Users,
} from "lucide-react";
import {
  PageLayout,
  PageLayoutBody,
  PageLayoutHeader,
} from "@workspace/ui/components/page-layout";
import { SidebarNav, type NavItem } from "@workspace/ui/components/SidebarNav";
import { hasAuthCenterAccess, useAuth } from "@/components/auth-context";
import { hasResourceAccess } from "@/components/permission";
import { AppTopNav } from "@/components/app-top-nav";
import { PageTransition } from "@/components/page-transition";

const AUTH_NAV_ITEMS: NavItem[] = [
  { key: "users", label: "用户管理", icon: Users, href: "/auth/users" },
  { key: "roles", label: "角色管理", icon: Shield, href: "/auth/roles" },
  { key: "permissions", label: "权限管理", icon: KeyRound, href: "/auth/permissions" },
  { key: "resources", label: "资源管理", icon: Boxes, href: "/auth/resources" },
  { key: "organizations", label: "组织管理", icon: Boxes, href: "/auth/organizations" },
  { key: "data-permission-policies", label: "数据权限", icon: Boxes, href: "/auth/data-permission-policies" },
  { key: "logs", label: "日志管理", icon: ScrollText, href: "/auth/logs" },
];

const AUTH_MENU_RESOURCES: Record<string, string> = {
  users: "menu.admin.users",
  roles: "menu.admin.roles",
  permissions: "menu.admin.permissions",
  resources: "menu.admin.resources",
  organizations: "menu.admin.organizations",
  "data-permission-policies": "menu.admin.data-permission-policies",
  logs: "menu.admin.logs",
};

export function DashboardShell({ children }: { children: React.ReactNode }) {
  const router = useRouter();
  const pathname = usePathname();
  const { user, hydrated } = useAuth();
  const canAccessAuth = hasAuthCenterAccess(user);
  // 匿名公开只读路径：内容详情页（/contents/<id> 单段）不设登录门禁，
  // 可见性由 auth 域「匿名访客」RBAC 控制。
  const isContentDetail = /^\/contents\/[^/]+$/.test(pathname);
  const PERSONAL_NAV_ITEMS: NavItem[] = [
    { key: "messages", label: "消息中心", icon: Bell, href: "/messages" },
  ];

  const visibleNavItems = [
    ...AUTH_NAV_ITEMS.filter((item) =>
      hasResourceAccess(user, AUTH_MENU_RESOURCES[item.key] ?? ""),
    ),
    ...PERSONAL_NAV_ITEMS,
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

  const isWorkflowSection =
    pathname === "/workflow" || pathname.startsWith("/workflow/");

  const isMedgoSection =
    pathname === "/medgo" || pathname.startsWith("/medgo/");

  const isAgenticSection =
    pathname === "/agentic" || pathname.startsWith("/agentic/");

  const isToolSection =
    pathname === "/tools" || pathname.startsWith("/tools/");

  const isResumeSection =
    pathname === "/resumes" || pathname.startsWith("/resumes/");

  const isStandaloneSection =
    isTagSection || isScheduleSection || isContentSection || isWorkflowSection || isMedgoSection || isAgenticSection || isToolSection || isResumeSection;

  const selectedKey = visibleNavItems.find((item) => item.href === pathname)?.key ?? visibleNavItems[0]?.key;
  const sidebarTitle = "认证管理后台";

  return (
    <PageLayout className="h-screen">
      <PageLayoutHeader inset={false} className="border-b-0">
        <AppTopNav />
      </PageLayoutHeader>
      <PageLayoutBody>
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
      </PageLayoutBody>
    </PageLayout>
  );
}
