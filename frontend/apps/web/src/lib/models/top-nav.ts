import type { NavBarItem } from "@workspace/ui/components/navbar";

/**
 * 顶部导航项。`resource` 是进入该菜单所需的资源码（auth 域 resources 表中
 * type=MENU 的记录，由 `/api/auth/info` 的 resourceIds 下发）。菜单可见性必须
 * 与后端鉴权一致：只渲染用户真正拿到资源码的入口，否则会出现「菜单点得开、
 * 接口 403」的不一致。
 *
 * `public: true` 的项不依赖登录态与资源码，所有访客始终可见（页面本身也是
 * 无需认证的纯前端功能）。
 */
export interface TopNavItem extends NavBarItem {
  resource?: string;
  public?: boolean;
}

/**
 * 全局顶部导航的唯一数据源。
 */
export const TOP_NAV_ITEMS: TopNavItem[] = [
  { id: "canvas", label: "无限画布", href: "/canvas", public: true },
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
 * public 项始终放行；其余项只放行 resourceIds 中显式包含对应 `menu.*` 的项。
 * 未登录时调用方传 undefined/null 即可（只保留 public 项）。
 * 后端各接口仍会独立鉴权，这里只负责让「看得见的入口」与「真正能进的页面」对齐。
 *
 * @param items 完整导航项（含 resource）
 * @param resourceIds 当前用户已授予的资源码；null/undefined 视为未授予任何菜单
 * @returns 可见导航项（去掉 resource/public 字段，交给 NavBar 消费）
 */
export function filterTopNavItems(
  items: readonly TopNavItem[],
  resourceIds?: string[] | null,
): NavBarItem[] {
  const granted = new Set(resourceIds ?? []);
  return items
    .filter(
      (item) =>
        item.public === true ||
        (item.resource !== undefined && granted.has(item.resource)),
    )
    .map((item) => ({
      id: item.id,
      label: item.label,
      icon: item.icon,
      href: item.href,
    }));
}
