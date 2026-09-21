import { describe, expect, it, vi } from "vitest";

import type { ApiRequest } from "@workspace/commons/transport";

import { createBackendSessionApi } from "./backend-session-api";

describe("createBackendSessionApi", () => {
  it("builds backend login requests with default WEB device type", async () => {
    const request = vi.fn(async () => ({}));
    const api = createBackendSessionApi(request as ApiRequest);

    await api.login({ identifier: "admin", password: "123456" });

    expect(request).toHaveBeenCalledWith("/api/auth/login", {
      method: "POST",
      body: JSON.stringify({
        identifier: "admin",
        password: "123456",
        deviceType: "WEB",
        deviceId: undefined,
      }),
      token: null,
      allowUnauthorized: true,
    });
  });

  it("builds refresh and logout backend requests", async () => {
    const request = vi.fn(async () => ({}));
    const api = createBackendSessionApi(request as ApiRequest);

    await api.refresh("refresh-1");
    await api.logout("access-1");
    await api.logoutAll("access-1");

    expect(request).toHaveBeenNthCalledWith(1, "/api/auth/refresh", {
      method: "POST",
      body: JSON.stringify({ refreshToken: "refresh-1" }),
      token: null,
      allowUnauthorized: true,
    });
    expect(request).toHaveBeenNthCalledWith(2, "/api/auth/logout", {
      method: "POST",
      token: "access-1",
      allowUnauthorized: true,
    });
    expect(request).toHaveBeenNthCalledWith(3, "/api/auth/logout-all", {
      method: "POST",
      token: "access-1",
      allowUnauthorized: true,
    });
  });
});
