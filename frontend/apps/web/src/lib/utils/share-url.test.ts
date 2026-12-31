import { describe, expect, it } from "vitest";

import { toSameOriginShareUrl } from "@/lib/utils/share-url";

describe("toSameOriginShareUrl", () => {
  it("keeps relative share paths on current origin", () => {
    expect(toSameOriginShareUrl("/api/public/share/token-1", "https://blog.example.com")).toBe(
      "https://blog.example.com/api/public/share/token-1",
    );
  });

  it("strips legacy gateway origin and forces current origin", () => {
    expect(
      toSameOriginShareUrl(
        "http://127.0.0.1:9005/api/public/share/token-1?from=card",
        "https://blog.example.com",
      ),
    ).toBe("https://blog.example.com/api/public/share/token-1?from=card");
  });
});
