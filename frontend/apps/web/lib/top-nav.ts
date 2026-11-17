import type { NavBarItem } from "@workspace/ui/components/navbar";

/**
 * 全局顶部导航的唯一数据源。
 *
 * `resource` 是进入该菜单所需的资源码（auth 域 resources 表中 type=MENU 的记录，
 * 由 `/api/auth/info` 的 resourceIds 下发）。菜单可见性必须与后端鉴权一致：
 * 只渲染用户真正拿到资源码的入口，否则会出现「菜单点得开、接口 403」的不一致。
 */
export const TOP_NAV_ITEMS: (NavBarItem & { resource: string })[] = [
  { id: "tags", label: "标签", href: "/tags", resource: "menu.tags" },
  { id: "auth", label: "认证中心", href: "/auth", resource: "menu.auth" },
  {
    id: "schedules",
    label: "日程管理",
    href: "/schedules",
    resource: "menu.schedules",
  },
  {
    id: "contents",
    label: "内容管理",
    href: "/contents",
    resource: "menu.contents",
  },
  { id: "resumes", label: "简历", href: "/resumes", resource: "menu.resumes" },
  { id: "medgo", label: "挂号管理", href: "/medgo", resource: "menu.medgo" },
  {
    id: "agentic",
    label: "智能体",
    href: "/agentic",
    resource: "menu.agentic",
  },
  { id: "tools", label: "工具箱", href: "/tools", resource: "menu.tools" },
];

/**
 * 按用户已授予的资源码过滤导航项。
 *
 * 只放行 resourceIds 中显式包含对应 `menu.*` 的项；未登录时调用方传空数组即可。
 * 后端各接口仍会独立鉴权，这里只负责让「看得见的入口」与「真正能进的页面」对齐。
 *
 * @param items 完整导航项（含 resource）
 * @param resourceIds 当前用户已授予的资源码；null/undefined 视为未授予任何菜单
 * @returns 可见导航项（去掉 resource 字段，交给 NavBar 消费）
 */
export function filterTopNavItems(
  items: readonly (NavBarItem & { resource: string })[],
  resourceIds?: string[] | null,
): NavBarItem[] {
  const granted = new Set(resourceIds ?? []);
  return items
    .filter((item) => granted.has(item.resource))
    .map(({ resource: _resource, ...item }) => item);
}
