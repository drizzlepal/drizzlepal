import {
  Boxes,
  KeyRound,
  LayoutDashboard,
  ScrollText,
  Shield,
  Users,
} from "lucide-react";
import type { NavItem } from "@workspace/ui/components/SidebarNav";

/**
 * 认证中心侧边栏子菜单定义。
 *
 * 顺序即默认子路由的候选顺序：访问 `/auth` 时取第一个已授权项的 `href`。
 * `resource` 与后端 `/api/auth/info` 下发的 `menu.*` 资源码一致。
 */
export interface AuthCenterNavItem extends NavItem {
  key: string;
  label: string;
  href: string;
  resource: string;
}

export const AUTH_CENTER_NAV_ITEMS: AuthCenterNavItem[] = [
  {
    key: "users",
    label: "用户管理",
    icon: Users,
    href: "/auth/users",
    resource: "menu.admin.users",
  },
  {
    key: "roles",
    label: "角色管理",
    icon: Shield,
    href: "/auth/roles",
    resource: "menu.admin.roles",
  },
  {
    key: "permissions",
    label: "权限管理",
    icon: KeyRound,
    href: "/auth/permissions",
    resource: "menu.admin.permissions",
  },
  {
    key: "resources",
    label: "资源管理",
    icon: Boxes,
    href: "/auth/resources",
    resource: "menu.admin.resources",
  },
  {
    key: "organizations",
    label: "组织管理",
    icon: Boxes,
    href: "/auth/organizations",
    resource: "menu.admin.organizations",
  },
  {
    key: "logs",
    label: "日志管理",
    icon: ScrollText,
    href: "/auth/logs",
    resource: "menu.admin.logs",
  },
  {
    key: "overview",
    label: "站长大屏",
    icon: LayoutDashboard,
    href: "/overview",
    resource: "menu.admin.overview",
  },
];

/** 按资源码过滤认证中心子菜单，保持 AUTH_CENTER_NAV_ITEMS 的既有顺序。 */
export function getVisibleAuthCenterNavItems(
  resourceIds?: string[] | null,
): AuthCenterNavItem[] {
  const granted = new Set(resourceIds ?? []);
  return AUTH_CENTER_NAV_ITEMS.filter((item) => granted.has(item.resource));
}

/** 解析访问 `/auth` 时的默认子路由；没有可见认证子菜单时返回 null。 */
export function resolveDefaultAuthCenterHref(
  resourceIds?: string[] | null,
): string | null {
  return getVisibleAuthCenterNavItems(resourceIds)[0]?.href ?? null;
}
