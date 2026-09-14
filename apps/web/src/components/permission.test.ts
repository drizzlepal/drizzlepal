import { describe, expect, it } from "vitest";

import { hasResourceAccess } from "@/components/permission";
import type { AuthUser } from "@workspace/domains-auth/domain";

describe("hasResourceAccess", () => {
  it("returns false when user is null", () => {
    expect(hasResourceAccess(null, "button.admin.users.create")).toBe(false);
  });

  it("returns true for empty resource list when resourceIds is undefined (legacy session)", () => {
    const user: AuthUser = { userId: "u1", username: "admin", roleIds: ["r1"] };
    expect(hasResourceAccess(user, "button.admin.users.create")).toBe(true);
  });

  it("returns true when resourceIds contains the code", () => {
    const user: AuthUser = {
      userId: "u1",
      username: "admin",
      resourceIds: ["menu.admin.users", "button.admin.users.delete"],
    };
    expect(hasResourceAccess(user, "menu.admin.users")).toBe(true);
    expect(hasResourceAccess(user, "button.admin.users.delete")).toBe(true);
  });

  it("returns false when resourceIds is an empty array", () => {
    const user: AuthUser = { userId: "u2", username: "viewer", roleIds: [], permissionIds: [], resourceIds: [] };
    expect(hasResourceAccess(user, "menu.admin.users")).toBe(false);
  });

  it("returns false when the code is not present", () => {
    const user: AuthUser = {
      userId: "u2",
      username: "viewer",
      resourceIds: ["menu.admin.users"],
    };
    expect(hasResourceAccess(user, "button.admin.users.delete")).toBe(false);
  });
});