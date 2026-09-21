import { beforeEach, describe, expect, it, vi } from "vitest";
import {
  cookieMaxAgeSeconds,
  isAccessTokenExpired,
  jwtExpSeconds,
  refreshTokens,
  tokenCookieBaseOptions,
} from "./proxy-auth-core";

function jwt(expSeconds: number): string {
  const enc = (obj: unknown) =>
    btoa(JSON.stringify(obj)).replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/g, "");
  const header = enc({ alg: "HS256", typ: "JWT" });
  const payload = enc({ exp: expSeconds });
  return `${header}.${payload}.dummy-signature`;
}

describe("proxy-auth-core", () => {
  describe("jwtExpSeconds", () => {
    it("extracts numeric exp claim from a JWT payload", () => {
      expect(jwtExpSeconds(jwt(1700000000))).toBe(1700000000);
    });

    it("returns undefined for non-JWT strings", () => {
      expect(jwtExpSeconds("not-a-token")).toBeUndefined();
      expect(jwtExpSeconds("")).toBeUndefined();
    });

    it("returns undefined when exp is missing", () => {
      const enc = (obj: unknown) => btoa(JSON.stringify(obj));
      expect(jwtExpSeconds(`${enc({ alg: "HS256" })}.${enc({ sub: "u1" })}.sig`)).toBeUndefined();
    });
  });

  describe("isAccessTokenExpired", () => {
    it("treats a null/empty access token as expired", () => {
      expect(isAccessTokenExpired(undefined)).toBe(true);
      expect(isAccessTokenExpired("")).toBe(true);
    });

    it("returns true when exp is in the past", () => {
      expect(isAccessTokenExpired(jwt(1700000000), 1700000500 * 1000)).toBe(true);
    });

    it("returns false when exp is still in the future", () => {
      expect(isAccessTokenExpired(jwt(1700000000), 1699999000 * 1000)).toBe(false);
    });

    it("returns false (let the backend decide) when exp cannot be decoded", () => {
      expect(isAccessTokenExpired("garbage", Date.now())).toBe(false);
    });
  });

  describe("cookieMaxAgeSeconds", () => {
    it("computes remaining seconds from an expiry timestamp", () => {
      const ms = Date.now() + 60000;
      expect(cookieMaxAgeSeconds(new Date(ms).toISOString())).toBe(60);
    });

    it("falls back to the default when parsing fails", () => {
      expect(cookieMaxAgeSeconds("not-a-date")).toBe(60 * 60 * 12);
      expect(cookieMaxAgeSeconds(undefined)).toBe(60 * 60 * 12);
    });

    it("never returns less than 1 second", () => {
      expect(cookieMaxAgeSeconds(new Date(Date.now() - 5000).toISOString())).toBeGreaterThanOrEqual(1);
    });
  });

  describe("cookie base options", () => {
    it("uses httpOnly lax and path /", () => {
      expect(tokenCookieBaseOptions).toMatchObject({ httpOnly: true, sameSite: "lax", path: "/" });
    });
  });

  describe("refreshTokens", () => {
    const BASE = "http://auth:9010";

    beforeEach(() => {
      vi.unstubAllGlobals();
    });

    it("returns the refreshed token bundle from the backend", async () => {
      const fetchMock = vi.fn().mockResolvedValue({
        ok: true,
        text: async () =>
          JSON.stringify({
            userId: "super.admin.user",
            sessionId: "s1",
            accessToken: "new-access",
            accessTokenExpiresAt: "2026-09-12T00:00:00Z",
            refreshToken: "new-refresh",
            refreshTokenExpiresAt: "2026-10-12T00:00:00Z",
          }),
      });
      vi.stubGlobal("fetch", fetchMock);

      await expect(refreshTokens("old-refresh", BASE, { error: vi.fn() })).resolves.toEqual({
        accessToken: "new-access",
        accessTokenExpiresAt: "2026-09-12T00:00:00Z",
        refreshToken: "new-refresh",
        refreshTokenExpiresAt: "2026-10-12T00:00:00Z",
      });

      expect(fetchMock).toHaveBeenCalledWith(
        `${BASE}/api/auth/refresh`,
        expect.objectContaining({
          method: "POST",
          body: JSON.stringify({ refreshToken: "old-refresh" }),
        }),
      );
    });

    it("coalesces concurrent calls for the same refresh token", async () => {
      let calls = 0;
      const fetchMock = vi.fn().mockImplementation(async () => {
        calls += 1;
        return {
          ok: true,
          text: async () =>
            JSON.stringify({
              accessToken: "token",
              accessTokenExpiresAt: "2026-09-12T00:00:00Z",
              refreshToken: "rotated",
              refreshTokenExpiresAt: "2026-10-12T00:00:00Z",
            }),
        };
      });
      vi.stubGlobal("fetch", fetchMock);

      const silentLogger = { error: vi.fn() };
      const [a, b, c] = await Promise.all([
        refreshTokens("same", BASE, silentLogger),
        refreshTokens("same", BASE, silentLogger),
        refreshTokens("same", BASE, silentLogger),
      ]);

      expect(calls).toBe(1);
      expect(a).toEqual(b);
      expect(b).toEqual(c);
    });

    it("returns null when the backend rejects the refresh", async () => {
      const fetchMock = vi.fn().mockResolvedValue({
        ok: false,
        status: 401,
        text: async () => JSON.stringify({ message: "刷新令牌无效" }),
      });
      vi.stubGlobal("fetch", fetchMock);

      await expect(refreshTokens("dead-refresh", BASE, { error: vi.fn() })).resolves.toBeNull();
    });

    it("returns null when the payload is missing an access token", async () => {
      const fetchMock = vi.fn().mockResolvedValue({
        ok: true,
        text: async () => JSON.stringify({ refreshToken: "only" }),
      });
      vi.stubGlobal("fetch", fetchMock);

      await expect(refreshTokens("r", BASE, { error: vi.fn() })).resolves.toBeNull();
    });

    it("returns null when the upstream call throws", async () => {
      const fetchMock = vi.fn().mockRejectedValue(new Error("ECONNREFUSED"));
      vi.stubGlobal("fetch", fetchMock);
      const logger = { error: vi.fn() };

      await expect(refreshTokens("r", BASE, logger)).resolves.toBeNull();
      expect(logger.error).toHaveBeenCalled();
    });
  });
});