"use client";

import * as React from "react";
import { usePathname, useRouter } from "next/navigation";
import {
  Boxes,
  ChevronDown,
  KeyRound,
  LayoutGrid,
  LogOut,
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
import { NavBar } from "@workspace/ui/components/navbar";
import { SidebarNav, type NavItem } from "@workspace/ui/components/SidebarNav";
import { ThemeToggle } from "@workspace/ui/components/theme-toggle";
import { hasAuthCenterAccess, useAuth } from "@/components/auth-context";

const NAV_ITEMS: NavItem[] = [
  { key: "users", label: "用户管理", icon: Users, href: "/auth" },
  { key: "roles", label: "角色管理", icon: Shield, href: "/auth/roles" },
  { key: "permissions", label: "权限管理", icon: KeyRound, href: "/auth/permissions" },
  { key: "resources", label: "资源管理", icon: Boxes, href: "/auth/resources" },
];

const TOP_NAV_ITEMS = [{ id: "auth", label: "认证中心" }];

export default function DashboardLayout({
  children,
}: {
  children: React.ReactNode;
}) {
  const router = useRouter();
  const pathname = usePathname();
  const { user, token, hydrated, logout } = useAuth();
  const canAccessAuth = hasAuthCenterAccess(user);

  const handleLogout = React.useCallback(async () => {
    await logout();
    router.replace("/");
  }, [logout, router]);

  React.useEffect(() => {
    if (hydrated && (!token || !canAccessAuth)) {
      router.replace("/");
    }
  }, [canAccessAuth, hydrated, token, router]);

  if (!hydrated || !token || !canAccessAuth) {
    return null;
  }

  const selectedKey =
    NAV_ITEMS.find((item) => item.href === pathname)?.key ?? "users";
  const activeTopNavId = "auth";

  return (
    <PageLayout className="h-screen">
      <PageLayoutHeader inset={false} className="border-b-0">
        <NavBar
          items={TOP_NAV_ITEMS}
          activeId={activeTopNavId}
          onNavigate={() => router.push("/auth")}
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
                  <Button variant="outline">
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
        <SidebarNav
          items={NAV_ITEMS}
          selectedKey={selectedKey}
          onSelect={(item) => item.href && router.push(item.href)}
          brand={(collapsed) =>
            collapsed ? (
              <Shield className="size-4 shrink-0 text-primary" />
            ) : (
              <div className="flex min-w-0 items-center gap-2 text-sm font-medium tracking-[-0.01em]">
                <Shield className="size-4 shrink-0 text-primary" />
                <span className="truncate">认证管理后台</span>
              </div>
            )
          }
        >
          <main className="min-h-0 flex-1 overflow-auto">{children}</main>
        </SidebarNav>
      </PageLayoutBody>
    </PageLayout>
  );
}
