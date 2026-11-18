import { describe, expect, it, vi } from "vitest";

import type { ApiRequest } from "@workspace/commons/transport";

import { createSettingsApi } from "./settings-api";

describe("createSettingsApi", () => {
  it("builds admin setting CRUD requests", async () => {
    const request = vi.fn(async () => ({}));
    const api = createSettingsApi(request as ApiRequest);

    await api.fetchAllSettings();
    await api.fetchSettingById("setting-1");
    await api.createSetting({ code: "test.key", name: "测试", settingType: "STRING" });
    await api.updateSetting("setting-1", { name: "更新" });
    await api.deleteSetting("setting-1");

    expect(request).toHaveBeenNthCalledWith(1, "/api/admin/settings");
    expect(request).toHaveBeenNthCalledWith(2, "/api/admin/settings/setting-1");
    expect(request).toHaveBeenNthCalledWith(3, "/api/admin/settings", {
      method: "POST",
      body: JSON.stringify({ code: "test.key", name: "测试", settingType: "STRING" }),
    });
    expect(request).toHaveBeenNthCalledWith(4, "/api/admin/settings/setting-1", {
      method: "PUT",
      body: JSON.stringify({ name: "更新" }),
    });
    expect(request).toHaveBeenNthCalledWith(5, "/api/admin/settings/setting-1", {
      method: "DELETE",
    });
  });

  it("builds setting tags requests", async () => {
    const request = vi.fn(async () => ({}));
    const api = createSettingsApi(request as ApiRequest);

    await api.fetchSettingTags("setting-1");
    await api.updateSettingTags("setting-1", { tagIds: ["t1", "t2"] });

    expect(request).toHaveBeenNthCalledWith(1, "/api/admin/settings/setting-1/tags");
    expect(request).toHaveBeenNthCalledWith(2, "/api/admin/settings/setting-1/tags", {
      method: "PUT",
      body: JSON.stringify({ tagIds: ["t1", "t2"] }),
    });
  });

  it("builds current-user and effective setting requests", async () => {
    const request = vi.fn(async () => ({}));
    const api = createSettingsApi(request as ApiRequest);

    await api.fetchCurrentUserSetting("dashboard.layout");
    await api.fetchEffectiveSetting("dashboard.layout");

    expect(request).toHaveBeenNthCalledWith(1, "/api/users/me/settings/dashboard.layout");
    expect(request).toHaveBeenNthCalledWith(2, "/api/settings/dashboard.layout/effective");
  });

  it("builds update requests for user and system settings", async () => {
    const request = vi.fn(async () => ({}));
    const api = createSettingsApi(request as ApiRequest);

    await api.updateCurrentUserSetting("dashboard.layout", { density: "compact" });
    await api.updateSystemSetting("dashboard.layout", { density: "comfortable" });

    expect(request).toHaveBeenNthCalledWith(1, "/api/users/me/settings/dashboard.layout", {
      method: "PUT",
      body: JSON.stringify({ value: { density: "compact" } }),
    });
    expect(request).toHaveBeenNthCalledWith(2, "/admin/system-settings/dashboard.layout", {
      method: "PUT",
      body: JSON.stringify({ value: { density: "comfortable" } }),
    });
  });

  it("builds per-user setting requests for admin user management", async () => {
    const request = vi.fn(async () => ({}));
    const api = createSettingsApi(request as ApiRequest);

    await api.fetchUserSetting("u1", "auth.security.loginIpWhitelist");
    await api.updateUserSetting("u1", "auth.security.loginIpWhitelist", "10.0.0.0/8");

    expect(request).toHaveBeenNthCalledWith(1, "/admin/user-settings/u1/auth.security.loginIpWhitelist");
    expect(request).toHaveBeenNthCalledWith(2, "/admin/user-settings/u1/auth.security.loginIpWhitelist", {
      method: "PUT",
      body: JSON.stringify({ value: "10.0.0.0/8" }),
    });
  });
});
