import { describe, expect, it, vi } from "vitest";

import type { ApiRequest } from "@workspace/commons/transport";

import { createSettingsApi } from "./settings-api";

describe("createSettingsApi", () => {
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

    await api.updateCurrentUserSetting("dashboard.layout", { value: { density: "compact" } });
    await api.updateSystemSetting("dashboard.layout", { value: { density: "comfortable" } });

    expect(request).toHaveBeenNthCalledWith(1, "/api/users/me/settings/dashboard.layout", {
      method: "PUT",
      body: JSON.stringify({ value: { density: "compact" } }),
    });
    expect(request).toHaveBeenNthCalledWith(2, "/admin/system-settings/dashboard.layout", {
      method: "PUT",
      body: JSON.stringify({ value: { density: "comfortable" } }),
    });
  });
});
