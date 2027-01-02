import { NextRequest } from "next/server";
import { describe, expect, it } from "vitest";

import { proxy } from "./proxy";

describe("proxy fingerprint resolution", () => {
  it("preserves incoming x-device-fingerprint header when fingerprint cookie is absent", async () => {
    const request = new NextRequest("http://localhost/api/bff/message/fetchMessages", {
      method: "POST",
      headers: { "x-device-fingerprint": "fp-1" },
    });

    const response = await proxy(request);

    expect(response.headers.get("x-middleware-request-x-device-fingerprint")).toBe("fp-1");
    expect(response.headers.get("set-cookie")).toContain(
      "drizzlepal_device_fingerprint=fp-1",
    );
  });

  it("generates a new fingerprint when both cookie and header are absent", async () => {
    const request = new NextRequest("http://localhost/api/bff/message/fetchMessages", {
      method: "POST",
    });

    const response = await proxy(request);

    expect(response.headers.get("x-middleware-request-x-device-fingerprint")).toMatch(
      /^[0-9a-f-]{36}$/,
    );
  });
});
