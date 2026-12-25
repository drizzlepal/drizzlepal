import { describe, expect, it, vi } from "vitest";

import type { ApiRequest } from "@workspace/commons/transport";

import { createContentApi } from "./content-api";

describe("createContentApi", () => {
  it("builds content page queries with filters", async () => {
    const request = vi.fn(async () => ({ records: [], total: 0, page: 1, size: 20 }));
    const api = createContentApi(request as ApiRequest);

    await api.fetchContentPage({ keyword: "alpha", type: "NOTE", tagIds: ["t1", "t2"], search: true });

    expect(request).toHaveBeenCalledWith(
      "/api/contents?page=1&size=20&keyword=alpha&type=NOTE&tagIds=t1%2Ct2&search=true",
    );
  });

  it("passes public scope for site-wide published lists", async () => {
    const request = vi.fn(async () => ({ records: [], total: 0, page: 1, size: 20 }));
    const api = createContentApi(request as ApiRequest);

    await api.fetchContentPage({ page: 1, size: 10, scope: "public" });

    expect(request).toHaveBeenCalledWith("/api/contents?page=1&size=10&scope=public");
  });

  it("passes sort option and omits the default heat sort", async () => {
    const request = vi.fn(async () => ({ records: [], total: 0, page: 1, size: 20 }));
    const api = createContentApi(request as ApiRequest);

    await api.fetchContentPage({ page: 1, size: 10, scope: "public", sort: "FEYNMAN" });
    await api.fetchContentPage({ page: 1, size: 10, scope: "public", sort: "LATEST" });
    await api.fetchContentPage({ page: 1, size: 10, scope: "public", sort: "HEAT" });

    expect(request).toHaveBeenNthCalledWith(1, "/api/contents?page=1&size=10&scope=public&sort=FEYNMAN");
    expect(request).toHaveBeenNthCalledWith(2, "/api/contents?page=1&size=10&scope=public&sort=LATEST");
    expect(request).toHaveBeenNthCalledWith(3, "/api/contents?page=1&size=10&scope=public");
  });

  it("posts payloads and passes anonymous token for shared content", async () => {
    const request = vi.fn(async () => ({}));
    const api = createContentApi(request as ApiRequest);

    await api.createContent({ title: "标题", type: "NOTE" });
    await api.fetchSharedContent("token-1");

    expect(request).toHaveBeenNthCalledWith(1, "/api/contents", {
      method: "POST",
      body: JSON.stringify({ title: "标题", type: "NOTE" }),
    });
    expect(request).toHaveBeenNthCalledWith(2, "/api/public/share/token-1", {
      token: null,
    });
  });

  it("passes idempotency key when creating content", async () => {
    const request = vi.fn(async () => ({}));
    const api = createContentApi(request as ApiRequest);

    await api.createContent({ title: "标题", type: "NOTE" }, "idem-key-1");

    expect(request).toHaveBeenCalledWith("/api/contents", {
      method: "POST",
      body: JSON.stringify({ title: "标题", type: "NOTE" }),
      headers: { "Idempotency-Key": "idem-key-1" },
    });
  });

  it("uploads attachments as FormData", async () => {
    const request = vi.fn(async () => ({}));
    const api = createContentApi(request as ApiRequest);
    const file = new File(["hello"], "hello.txt", { type: "text/plain" });

    await api.uploadContentAttachment("content-1", file);

    const call = request.mock.calls[0] as
      | [string, { method?: string; body?: FormData } | undefined]
      | undefined;
    const options = call?.[1];
    expect(options?.method).toBe("POST");
    expect(options?.body).toBeInstanceOf(FormData);
    expect((options?.body as FormData).get("file")).toBe(file);
  });
});
