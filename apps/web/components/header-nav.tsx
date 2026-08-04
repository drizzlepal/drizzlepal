"use client";

import Link from "next/link";
import { usePathname } from "next/navigation";
import {
  Calendar,
  Tags,
  Home,
  Users,
  Shield,
  Key,
  Package,
  FileText,
  Settings,
  FolderOpen,
  Bot,
  Wrench,
} from "lucide-react";
import { ThemeToggle } from "@/components/theme-toggle";
import { UserMenu } from "@/components/user-menu";
import { useAuth } from "@/components/auth-context";

const navItems = [
  { href: "/", label: "首页", icon: Home },
  { href: "/toolbox", label: "工具箱", icon: Wrench },
  { href: "/schedules", label: "日程管理", icon: Calendar },
  { href: "/tags", label: "标签管理", icon: Tags },
  { href: "/contents", label: "内容管理", icon: FileText },
  { href: "/files", label: "文件管理", icon: FolderOpen },
  { href: "/agent", label: "智能代理", icon: Bot },
  { href: "/settings", label: "系统设置", icon: Settings },
];

const adminNavItems = [
  { href: "/users", label: "用户管理", icon: Users },
  { href: "/roles", label: "角色管理", icon: Shield },
  { href: "/permissions", label: "权限管理", icon: Key },
  { href: "/resources", label: "资源管理", icon: Package },
];

export function HeaderNav() {
  const pathname = usePathname();
  const { user } = useAuth();
  const isAdmin = user?.roleName === "admin";

  return (
    <div className="flex items-center gap-6">
      {navItems.map((item) => (
        <Link
          key={item.href}
          href={item.href}
          className={`flex items-center gap-2 text-sm transition-colors ${
            pathname === item.href
              ? "text-foreground font-medium"
              : "text-muted-foreground hover:text-foreground"
          }`}
        >
          <item.icon className="size-4" />
          {item.label}
        </Link>
      ))}
      {isAdmin &&
        adminNavItems.map((item) => (
          <Link
            key={item.href}
            href={item.href}
            className={`flex items-center gap-2 text-sm transition-colors ${
              pathname === item.href
                ? "text-foreground font-medium"
                : "text-muted-foreground hover:text-foreground"
            }`}
          >
            <item.icon className="size-4" />
            {item.label}
          </Link>
        ))}
      <ThemeToggle />
      <UserMenu />
    </div>
  );
}
