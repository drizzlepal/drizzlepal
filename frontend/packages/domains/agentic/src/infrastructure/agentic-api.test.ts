import { describe, expect, it, vi } from "vitest";
import { createAgenticApi } from "./agentic-api";

describe("createAgenticApi", () => {
  it("fetchProviders", async () => {
    const request = vi.fn().mockResolvedValue({ records: [], total: 0, page: 1, size: 10 });
    const api = createAgenticApi(request);
    const res = await api.fetchProviders({ page: 1, size: 10 });
    expect(res.total).toBe(0);
    expect(request).toHaveBeenCalledWith("/api/agentic/providers?page=1&size=10");
  });

  it("createProvider posts JSON body", async () => {
    const request = vi.fn().mockResolvedValue({ id: "p1", name: "x" });
    const api = createAgenticApi(request);
    await api.createProvider({ name: "x", baseUrl: "u", apiKey: "k", defaultModel: "m" });
    expect(request).toHaveBeenCalledWith("/api/agentic/providers", {
      method: "POST",
      body: JSON.stringify({ name: "x", baseUrl: "u", apiKey: "k", defaultModel: "m" }),
    });
  });
});
