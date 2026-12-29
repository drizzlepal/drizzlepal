import { describe, expect, it } from "vitest";

import {
  ApiError,
  getErrorMessage,
  getErrorStatus,
  isAuthError,
  TOKEN_INVALID_MESSAGE,
} from "./index";

describe("error helpers", () => {
  it("keeps ApiError status and message", () => {
    const error = new ApiError("boom", 401);

    expect(error.name).toBe("ApiError");
    expect(error.message).toBe("boom");
    expect(error.status).toBe(401);
    expect(getErrorStatus(error)).toBe(401);
  });

  it("extracts useful messages from different error shapes", () => {
    expect(getErrorMessage(new Error("failed"))).toBe("failed");
    expect(getErrorMessage({ message: "bad request" })).toBe("bad request");
    expect(getErrorMessage({})).toBe("操作失败");
    expect(getErrorMessage(null, "fallback")).toBe("fallback");
    expect(getErrorStatus({ status: 403 })).toBe(403);
    expect(getErrorStatus(new Error("no status"))).toBeUndefined();
  });

  describe("isAuthError", () => {
    it("recognizes ApiError with 401 status", () => {
      expect(isAuthError(new ApiError(TOKEN_INVALID_MESSAGE, 401))).toBe(true);
      expect(isAuthError(new ApiError("other failure", 401))).toBe(true);
    });

    it("recognizes ApiError with token-invalid message", () => {
      expect(isAuthError(new ApiError(TOKEN_INVALID_MESSAGE, 403))).toBe(true);
    });

    it("recognizes serialized error with traceId suffix from server action", () => {
      // Server Action 跨边界序列化会丢失 instanceof ApiError，且消息带 [traceId: ...] 后缀
      const serialized = {
        name: "ApiError",
        message: `${TOKEN_INVALID_MESSAGE} [traceId: 0eb03b9d-c401-4975-9154-b147063ebe50]`,
        stack: ["serverFetch"],
      };
      expect(isAuthError(serialized)).toBe(true);
      expect(isAuthError(new Error(`${TOKEN_INVALID_MESSAGE} [traceId: abc]`))).toBe(true);
    });

    it("recognizes plain object with 401 status", () => {
      expect(isAuthError({ message: "anything", status: 401 })).toBe(true);
    });

    it("rejects non-auth errors", () => {
      expect(isAuthError(new ApiError("请求失败 (500)", 500))).toBe(false);
      expect(isAuthError(new Error("发表失败"))).toBe(false);
      expect(isAuthError({ message: "当前用户不存在或访问令牌已失效" })).toBe(false);
      expect(isAuthError(null)).toBe(false);
      expect(isAuthError(undefined)).toBe(false);
      expect(isAuthError("string error")).toBe(false);
    });
  });
});
