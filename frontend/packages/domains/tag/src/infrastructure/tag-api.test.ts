import { describe, expect, it, vi } from "vitest";

import type { ApiRequest } from "@workspace/commons/transport";

import { createTagApi } from "./tag-api";

describe("createTagApi", () => {
  it("builds paged tag queries", async () => {
    const request = vi.fn(async () => ({ records: [], total: 0, page: 1, size: 20 }));
    const api = createTagApi(request as ApiRequest);

    await api.fetchTags({ keyword: "alpha", categoryId: "c1" });

    expect(request).toHaveBeenCalledWith(
      "/admin/tags?page=1&size=20&keyword=alpha&categoryId=c1",
    );
  });

  it("posts tag payloads and reads category tree", async () => {
    const request = vi.fn(async () => ({}));
    const api = createTagApi(request as ApiRequest);

    await api.fetchTagCategoryTree();
    await api.createTag({ name: "Tag A", categoryId: "cat-1", color: null });

    expect(request).toHaveBeenNthCalledWith(1, "/admin/tag-categories/tree");
    expect(request).toHaveBeenNthCalledWith(2, "/admin/tags", {
      method: "POST",
      body: JSON.stringify({ name: "Tag A", categoryId: "cat-1", color: null }),
    });
  });
});
