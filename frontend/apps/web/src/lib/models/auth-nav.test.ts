import { describe, expect, it } from "vitest";

import {
  AUTH_CENTER_NAV_ITEMS,
  getVisibleAuthCenterNavItems,
  resolveDefaultAuthCenterHref,
} from "@/lib/models/auth-nav";

describe("auth center nav", () => {
  it("keeps the existing sidebar order and resource codes", () => {
    expect(AUTH_CENTER_NAV_ITEMS.map((item) => item.key)).toEqual([
      "users",
      "roles",
      "permissions",
      "resources",
      "organizations",
      "logs",
      "overview",
    ]);
    expect(AUTH_CENTER_NAV_ITEMS.map((item) => [item.href, item.resource])).toEqual([
      ["/auth/users", "menu.admin.users"],
      ["/auth/roles", "menu.admin.roles"],
      ["/auth/permissions", "menu.admin.permissions"],
      ["/auth/resources", "menu.admin.resources"],
      ["/auth/organizations", "menu.admin.organizations"],
      ["/auth/logs", "menu.admin.logs"],
      ["/overview", "menu.admin.overview"],
    ]);
  });

  it("filters items by resourceIds while preserving sidebar order", () => {
    const visible = getVisibleAuthCenterNavItems([
      "menu.auth",
      "menu.admin.overview",
      "menu.admin.logs",
      "menu.tags",
      "menu.admin.roles",
    ]);

    expect(visible.map((item) => item.key)).toEqual(["roles", "logs", "overview"]);
  });

  it("resolves the first visible submenu as the default route", () => {
    expect(
      resolveDefaultAuthCenterHref([
        "menu.auth",
        "menu.admin.roles",
        "menu.admin.logs",
      ]),
    ).toBe("/auth/roles");
    expect(
      resolveDefaultAuthCenterHref(
        AUTH_CENTER_NAV_ITEMS.map((item) => item.resource),
      ),
    ).toBe("/auth/users");
    expect(resolveDefaultAuthCenterHref(["menu.admin.overview"])).toBe("/overview");
    expect(resolveDefaultAuthCenterHref(["menu.auth"])).toBeNull();
    expect(resolveDefaultAuthCenterHref([])).toBeNull();
    expect(resolveDefaultAuthCenterHref(undefined)).toBeNull();
  });
});
