"use client";

import * as React from "react";
import { usePathname, useRouter } from "next/navigation";
import { Boxes, KeyRound, LogOut, Shield, Users } from "lucide-react";
import { Button } from "@workspace/ui/components/button";
import { SidebarNav, type NavItem } from "@workspace/ui/components/SidebarNav";
import { useAuth } from "@/components/auth-context";

const NAV_ITEMS: NavItem[] = [
  { key: "users", label: "用户管理", icon: Users, href: "/" },
  { key: "roles", label: "角色管理", icon: Shield, href: "/roles" },
  { key: "permissions", label: "权限管理", icon: KeyRound, href: "/permissions" },
  { key: "resources", label: "资源管理", icon: Boxes, href: "/resources" },
];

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

  return (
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
      header={
        <div className="flex items-center justify-end gap-2">
          {user && (
            <Button variant="ghost" size="sm">
              <Users className="size-4 text-muted-foreground" />
              {user.username}
            </Button>
          )}
          <Button variant="outline" size="sm" onClick={handleLogout}>
            <LogOut />
            退出登录
          </Button>
        </div>
      }
    >
      <main className="min-h-0 flex-1 overflow-auto p-6">{children}</main>
    </SidebarNav>
  );
}
