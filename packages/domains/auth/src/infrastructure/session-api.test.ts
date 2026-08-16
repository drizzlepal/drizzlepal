import { afterEach, describe, expect, it, vi } from "vitest";

import {
  AUTH_USER_KEY,
  getOrCreateDeviceId,
  login,
  logout,
  logoutAllSessions,
  refresh,
} from "./session-api";

function createLocalStorage() {
  const store = new Map<string, string>();

  return {
    getItem: (key: string) => store.get(key) ?? null,
    setItem: (key: string, value: string) => {
      store.set(key, value);
    },
  };
}

afterEach(() => {
  vi.restoreAllMocks();
  vi.unstubAllGlobals();
});

describe("session-api", () => {
  it("exports the session user storage key", () => {
    expect(AUTH_USER_KEY).toBe("auth_user");
  });

  it("creates and reuses a browser device id", () => {
    const localStorage = createLocalStorage();
    const randomUUID = vi.fn(() => "device-1");

    vi.stubGlobal("window", {
      localStorage,
      crypto: { randomUUID },
    });

    expect(getOrCreateDeviceId()).toBe("device-1");
    expect(getOrCreateDeviceId()).toBe("device-1");
    expect(randomUUID).toHaveBeenCalledTimes(1);
  });

  it("returns an empty device id on the server", () => {
    expect(getOrCreateDeviceId()).toBe("");
  });

  it("calls login/refresh/logout session routes", async () => {
    const fetchMock = vi.fn()
      .mockResolvedValueOnce({ ok: true, json: async () => ({ userId: "u1", username: "admin" }) })
      .mockResolvedValueOnce({ ok: true, json: async () => ({}) })
      .mockResolvedValueOnce({ ok: true, json: async () => ({}) })
      .mockResolvedValueOnce({ ok: true, json: async () => ({}) });
    vi.stubGlobal("fetch", fetchMock);

    await expect(login({ identifier: "admin", password: "123" })).resolves.toEqual({
      userId: "u1",
      username: "admin",
    });
    await expect(refresh()).resolves.toBeUndefined();
    await expect(logout()).resolves.toBeUndefined();
    await expect(logoutAllSessions()).resolves.toBeUndefined();

    expect(fetchMock).toHaveBeenNthCalledWith(1, "/api/session/login", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ identifier: "admin", password: "123" }),
    });
    expect(fetchMock).toHaveBeenNthCalledWith(2, "/api/session/refresh", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({}),
    });
    expect(fetchMock).toHaveBeenNthCalledWith(3, "/api/session/logout", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({}),
    });
    expect(fetchMock).toHaveBeenNthCalledWith(4, "/api/session/logout-all", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({}),
    });
  });

  it("throws backend error messages on failed session requests", async () => {
    vi.stubGlobal("fetch", vi.fn().mockResolvedValue({
      ok: false,
      json: async () => ({ message: "登录失败" }),
    }));

    await expect(login({ identifier: "admin", password: "bad" })).rejects.toThrow("登录失败");
  });
});
