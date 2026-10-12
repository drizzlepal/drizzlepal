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

  it("fetchSessions with status filter", async () => {
    const request = vi.fn().mockResolvedValue({ records: [], total: 0, page: 1, size: 20 });
    const api = createAgenticApi(request);
    await api.fetchSessions({ page: 1, size: 20, status: "ACTIVE" });
    expect(request).toHaveBeenCalledWith("/api/agentic/sessions?page=1&size=20&status=ACTIVE");
  });

  it("createSession posts JSON body", async () => {
    const request = vi.fn().mockResolvedValue({ id: "s1", title: "t" });
    const api = createAgenticApi(request);
    await api.createSession({ title: "t", providerId: "p1", model: "m" });
    expect(request).toHaveBeenCalledWith("/api/agentic/sessions", {
      method: "POST",
      body: JSON.stringify({ title: "t", providerId: "p1", model: "m" }),
    });
  });

  it("fetchSession returns detail", async () => {
    const request = vi.fn().mockResolvedValue({ id: "s1", messages: [] });
    const api = createAgenticApi(request);
    const res = await api.fetchSession("s1");
    expect(res.id).toBe("s1");
    expect(request).toHaveBeenCalledWith("/api/agentic/sessions/s1");
  });

  it("archiveSession uses PUT", async () => {
    const request = vi.fn().mockResolvedValue(undefined);
    const api = createAgenticApi(request);
    await api.archiveSession("s1");
    expect(request).toHaveBeenCalledWith("/api/agentic/sessions/s1/archive", { method: "PUT" });
  });

  it("restoreSession uses PUT", async () => {
    const request = vi.fn().mockResolvedValue(undefined);
    const api = createAgenticApi(request);
    await api.restoreSession("s1");
    expect(request).toHaveBeenCalledWith("/api/agentic/sessions/s1/restore", { method: "PUT" });
  });

  it("deleteSession uses DELETE", async () => {
    const request = vi.fn().mockResolvedValue(undefined);
    const api = createAgenticApi(request);
    await api.deleteSession("s1");
    expect(request).toHaveBeenCalledWith("/api/agentic/sessions/s1", { method: "DELETE" });
  });

  it("sendMessage posts to session messages endpoint", async () => {
    const request = vi.fn().mockResolvedValue({ id: "m1", role: "ASSISTANT" });
    const api = createAgenticApi(request);
    await api.sendMessage({
      sessionId: "s1",
      providerId: "p1",
      model: "m",
      content: "hello",
    });
    expect(request).toHaveBeenCalledWith("/api/agentic/sessions/s1/messages", {
      method: "POST",
      body: JSON.stringify({ providerId: "p1", model: "m", content: "hello" }),
    });
  });

  it("fetchMessages with pagination", async () => {
    const request = vi.fn().mockResolvedValue({ records: [], total: 0, page: 1, size: 50 });
    const api = createAgenticApi(request);
    await api.fetchMessages("s1", { page: 1, size: 50 });
    expect(request).toHaveBeenCalledWith("/api/agentic/sessions/s1/messages?page=1&size=50");
  });
});
