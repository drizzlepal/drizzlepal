import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";

const { serverFetchMock } = vi.hoisted(() => ({
  serverFetchMock: vi.fn(),
}));

vi.mock("@/lib/server/http/fetch", () => ({
  serverFetch: serverFetchMock,
}));

import {
  ApiError,
  getErrorMessage,
  getErrorStatus,
  isAuthError,
} from "@workspace/commons/errors";

import { createTag, fetchTags } from "@/lib/client/apis/tag-api";
import { invokeServerApi } from "@/lib/server/api/api-actions";

describe("server action error middleware", () => {
  beforeEach(() => {
    // 这些用例验证服务端直接调用分支（浏览器侧会走 /api/bff）
    vi.stubGlobal("window", undefined);
    serverFetchMock.mockReset();
  });

  afterEach(() => {
    vi.unstubAllGlobals();
  });

  it("returns successful values transparently", async () => {
    const page = { records: [], total: 0, page: 1, size: 20 };
    serverFetchMock.mockResolvedValue(page);

    await expect(fetchTags({ page: 1, size: 20 })).resolves.toEqual(page);
  });

  it("serializes business errors at the Server Action boundary and restores ApiError for callers", async () => {
    serverFetchMock.mockRejectedValue(
      new ApiError(
        "该颜色已被其他标签占用: rgba(59, 130, 246, 1) [traceId: trace-1]",
        400,
      ),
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
    serverFetchMock.mockRejectedValue(new ApiError("当前用户不存在或访问令牌无效", 401));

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
