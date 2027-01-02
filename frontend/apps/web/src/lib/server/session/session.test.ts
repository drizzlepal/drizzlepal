import { beforeEach, describe, expect, it, vi } from "vitest";

const { cookiesMock } = vi.hoisted(() => ({
  cookiesMock: vi.fn(),
}));

vi.mock("next/headers", () => ({
  cookies: cookiesMock,
}));

import {
  ACCESS_TOKEN_COOKIE,
  REFRESH_TOKEN_COOKIE,
  persistSessionTokens,
} from "@/lib/server/session/session";

describe("persistSessionTokens", () => {
  beforeEach(() => {
    cookiesMock.mockReset();
  });

  it("writes refreshed access and refresh tokens to cookies", async () => {
    const set = vi.fn();
    cookiesMock.mockResolvedValue({ set });

    await persistSessionTokens({
      accessToken: "access-2",
      accessTokenExpiresAt: new Date(Date.now() + 3600_000).toISOString(),
      refreshToken: "refresh-2",
      refreshTokenExpiresAt: new Date(Date.now() + 86400_000).toISOString(),
    });

    expect(set).toHaveBeenCalledWith(
      ACCESS_TOKEN_COOKIE,
      "access-2",
      expect.objectContaining({ httpOnly: true, path: "/" }),
    );
    expect(set).toHaveBeenCalledWith(
      REFRESH_TOKEN_COOKIE,
      "refresh-2",
      expect.objectContaining({ httpOnly: true, path: "/" }),
    );
  });

  it("does not throw when cookies cannot be written during Server Component rendering", async () => {
    cookiesMock.mockResolvedValue({
      set: () => {
        throw new Error("Cookies can only be modified in a Server Action or Route Handler");
      },
    });

    await expect(
      persistSessionTokens({ accessToken: "access-2", refreshToken: "refresh-2" }),
    ).resolves.toBeUndefined();
  });
});
