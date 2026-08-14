import { describe, expect, it } from "vitest";

import { ApiError, getErrorMessage } from "./index";

describe("error helpers", () => {
  it("keeps ApiError status and message", () => {
    const error = new ApiError("boom", 401);

    expect(error.name).toBe("ApiError");
    expect(error.message).toBe("boom");
    expect(error.status).toBe(401);
  });

  it("extracts useful messages from different error shapes", () => {
    expect(getErrorMessage(new Error("failed"))).toBe("failed");
    expect(getErrorMessage({ message: "bad request" })).toBe("bad request");
    expect(getErrorMessage({})).toBe("操作失败");
    expect(getErrorMessage(null, "fallback")).toBe("fallback");
  });
});
