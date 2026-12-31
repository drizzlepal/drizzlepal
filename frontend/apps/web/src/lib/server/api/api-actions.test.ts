import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";

const { fetchMock, serverFetchMock } = vi.hoisted(() => ({
  fetchMock: vi.fn(),
  serverFetchMock: vi.fn(),
}));

vi.mock("next/headers", () => ({
  cookies: vi.fn(() => ({
    get: vi.fn(() => ({ value: undefined })),
  })),
  headers: vi.fn(() => ({
    get: vi.fn(() => undefined),
  })),
}));

vi.mock("@/lib/server/http/fetch", () => ({
  serverFetch: serverFetchMock,
}));

globalThis.fetch = fetchMock;
vi.stubGlobal("window", undefined);

import {
  ApiError,
  getErrorMessage,
  getErrorStatus,
  isAuthError,
} from "@workspace/commons/errors";

import { createTag, fetchTags } from "@/lib/client/apis/tag-api";
import { invokeServerApi } from "@/lib/server/api/api-actions";

function mockApiResponse(value: unknown, status = 200) {
  fetchMock.mockResolvedValue(
    new Response(JSON.stringify({ ok: true, value }), {
      status,
      headers: { "Content-Type": "application/json" },
    }),
  );
}

function mockApiError(message: string, status: number) {
  fetchMock.mockResolvedValue(
    new Response(
      JSON.stringify({ ok: false, error: { name: "ApiError", message, status } }),
      {
        status,
        headers: { "Content-Type": "application/json" },
      },
    ),
  );
}

describe("server action error middleware", () => {
  beforeEach(() => {
    fetchMock.mockReset();
    serverFetchMock.mockReset();
    mockApiResponse({});
  });

  afterEach(() => {
    vi.unstubAllGlobals();
  });

  it("returns successful values transparently", async () => {
    const page = { records: [], total: 0, page: 1, size: 20 };
    mockApiResponse(page);

    await expect(fetchTags({ page: 1, size: 20 })).resolves.toEqual(page);
  });

  it("serializes business errors at the Server Action boundary and restores ApiError for callers", async () => {
    mockApiError(
      "该颜色已被其他标签占用: rgba(59, 130, 246, 1) [traceId: trace-1]",
      400,
    );

    let caught: unknown;
    try {
      await createTag({ name: "日程", categoryIds: ["cat-1"] });
    } catch (error) {
      caught = error;
    }

    expect(caught).toBeInstanceOf(ApiError);
    expect(getErrorMessage(caught)).toBe(
      "该颜色已被其他标签占用: rgba(59, 130, 246, 1) [traceId: trace-1]",
    );
    expect(getErrorStatus(caught)).toBe(400);
    expect(isAuthError(caught)).toBe(false);
  });

  it("never throws business errors across the Server Action boundary", async () => {
    serverFetchMock.mockRejectedValue(
      new ApiError("当前用户不存在或访问令牌无效", 401),
    );

    const result = await invokeServerApi("tag", "createTag", [
      { name: "日程", categoryIds: ["cat-1"] },
    ]);

    expect(result).toEqual({
      ok: false,
      error: {
        name: "ApiError",
        message: "当前用户不存在或访问令牌无效",
        status: 401,
      },
    });
  });

  it("returns a serializable error for unknown scopes or methods", async () => {
    const missingScope = await invokeServerApi("nope", "run", []);
    const missingMethod = await invokeServerApi("tag", "nope", []);

    expect(missingScope.ok).toBe(false);
    expect(missingMethod.ok).toBe(false);
    if (!missingScope.ok) {
      expect(missingScope.error.status).toBe(404);
    }
  });
});
