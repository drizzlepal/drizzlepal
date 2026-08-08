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
import { useAuth } from "@/components/auth-context";

const NAV_ITEMS: NavItem[] = [
  { key: "users", label: "用户管理", icon: Users, href: "/" },
  { key: "roles", label: "角色管理", icon: Shield, href: "/roles" },
  { key: "permissions", label: "权限管理", icon: KeyRound, href: "/permissions" },
  { key: "resources", label: "资源管理", icon: Boxes, href: "/resources" },
];

const TOP_NAV_ITEMS = [
  { id: "identity", label: "账号与角色" },
  { id: "governance", label: "权限与资源" },
];

function getTopNavActiveId(pathname: string) {
  if (pathname === "/permissions" || pathname === "/resources") {
    return "governance";
  }

  return "identity";
}

function getPrimaryRoute(topNavId: string) {
  return topNavId === "governance" ? "/permissions" : "/";
}

export default function DashboardLayout({
  children,
}: {
  children: React.ReactNode;
}) {
  const router = useRouter();
  const pathname = usePathname();
  const { user, token, hydrated, logout } = useAuth();

  const handleLogout = React.useCallback(async () => {
    await logout();
    router.replace("/login");
  }, [logout, router]);

  React.useEffect(() => {
    if (hydrated && !token) {
      router.replace("/login");
    }
  }, [hydrated, token, router]);

  if (!hydrated || !token) {
    return null;
  }

  const selectedKey =
    NAV_ITEMS.find((item) => item.href === pathname)?.key ?? "users";
  const activeTopNavId = getTopNavActiveId(pathname);

  return (
    <PageLayout className="h-screen">
      <PageLayoutHeader inset={false} className="border-b-0">
        <NavBar
          items={TOP_NAV_ITEMS}
          activeId={activeTopNavId}
          onNavigate={(id) => router.push(getPrimaryRoute(id))}
          brand={
            <div className="flex min-w-0 items-center gap-3">
              <LayoutGrid className="size-5 shrink-0" />
              <div className="min-w-0">
                <div className="truncate text-[0.9375rem] font-semibold tracking-[-0.02em]">
                  DrizzlePal 控制台
                </div>
                <div className="truncate text-[0.75rem] text-muted-foreground">
                  认证与权限系统工作区
                </div>
              </div>
            </div>
          }
          actions={
            <>
              <ThemeToggle />
              <DropdownMenu>
                <DropdownMenuTrigger asChild>
                  <Button variant="outline" size="sm">
                    <Settings2 className="size-4" />
                    系统功能
                    <ChevronDown className="size-4 text-muted-foreground" />
                  </Button>
                </DropdownMenuTrigger>
                <DropdownMenuContent align="end" className="w-72 min-w-72">
                  <DropdownMenuLabel className="px-2.5 py-2">
                    <div className="flex flex-col gap-1">
                      <span className="text-sm font-medium">{user?.username ?? "当前用户"}</span>
                      <span className="text-xs font-normal text-muted-foreground">
                        管理端系统快捷操作
                      </span>
                    </div>
                  </DropdownMenuLabel>
                  <DropdownMenuSeparator />
                  <DropdownMenuItem onSelect={() => router.push("/")}>
                    <Users className="size-4" />
                    用户管理
                  </DropdownMenuItem>
                  <DropdownMenuItem onSelect={() => router.push("/roles")}>
                    <Shield className="size-4" />
                    角色管理
                  </DropdownMenuItem>
                  <DropdownMenuItem onSelect={() => router.push("/permissions")}>
                    <KeyRound className="size-4" />
                    权限管理
                  </DropdownMenuItem>
                  <DropdownMenuItem onSelect={() => router.push("/resources")}>
                    <Boxes className="size-4" />
                    资源管理
                  </DropdownMenuItem>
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
          header={<div />}
        >
          <main className="min-h-0 flex-1 overflow-auto">{children}</main>
        </SidebarNav>
      </PageLayoutBody>
    </PageLayout>
  );
}
