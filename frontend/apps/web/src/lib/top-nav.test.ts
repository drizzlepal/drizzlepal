import { describe, expect, it } from "vitest";

import { TOP_NAV_ITEMS, filterTopNavItems } from "@/lib/top-nav";

describe("filterTopNavItems", () => {
  it("只放行用户拿到 menu.* 资源码的菜单", () => {
    // liuxiaoyong 这类只授了内容/工具的场景：不应看见其余六个菜单
    const visible = filterTopNavItems(TOP_NAV_ITEMS, [
      "api.content.public.read",
      "menu.contents",
      "api.tools.execute",
      "menu.tools",
    ]);

    expect(visible.map((item) => item.id)).toEqual(["contents", "tools"]);
  });

  it("超级管理员拿到全部 menu.* 时展示全部导航", () => {
    const allResources = TOP_NAV_ITEMS.map((item) => item.resource);
    const visible = filterTopNavItems(TOP_NAV_ITEMS, allResources);

    expect(visible).toHaveLength(TOP_NAV_ITEMS.length);
    expect(visible.map((item) => item.id)).toEqual(
      TOP_NAV_ITEMS.map((item) => item.id),
    );
  });

  it("未登录或资源码缺失时一个菜单都不渲染", () => {
    expect(filterTopNavItems(TOP_NAV_ITEMS, [])).toEqual([]);
    expect(filterTopNavItems(TOP_NAV_ITEMS, undefined)).toEqual([]);
    expect(filterTopNavItems(TOP_NAV_ITEMS, null)).toEqual([]);
  });

  it("api.* 资源码不能顶替 menu.*（菜单与接口资源分开判定）", () => {
    const visible = filterTopNavItems(TOP_NAV_ITEMS, [
      "api.tools.execute",
      "api.tools.page",
      "api.content.public.read",
    ]);

    expect(visible).toEqual([]);
  });

  it("返回项不携带 resource 字段，避免下游消费方误用", () => {
    const visible = filterTopNavItems(TOP_NAV_ITEMS, ["menu.tags"]);

    expect(visible).toHaveLength(1);
    expect(visible[0]).not.toHaveProperty("resource");
    expect(visible[0]).toMatchObject({ id: "tags", href: "/tags" });
  });
});
