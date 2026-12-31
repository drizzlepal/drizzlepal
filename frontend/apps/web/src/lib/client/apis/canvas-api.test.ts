import { afterEach, describe, expect, it, vi } from "vitest";

import {
  CanvasApiError,
  fetchSharedCanvas,
  saveSharedCanvas,
  uploadCanvasAsset,
} from "@/lib/client/apis/canvas-api";

function apiResponse(value: unknown, status = 200): Response {
  return new Response(JSON.stringify({ ok: true, value }), {
    status,
    headers: { "Content-Type": "application/json" },
  });
}

function bffUrl(method: string) {
  return `/api/bff/canvas/${method}`;
}

describe("canvas-api", () => {
  afterEach(() => {
    vi.restoreAllMocks();
    vi.unstubAllGlobals();
  });

  it("读取共享画布", async () => {
    const document = { id: "shared", sceneJson: "{}", version: 3 };
    const fetchMock = vi.fn().mockResolvedValue(apiResponse(document));
    globalThis.fetch = fetchMock;

    await expect(fetchSharedCanvas()).resolves.toEqual(document);
    expect(fetchMock).toHaveBeenCalledWith(
      bffUrl("fetchSharedCanvas"),
      expect.objectContaining({
        method: "POST",
        body: JSON.stringify({ args: [] }),
      }),
    );
  });

  it("写入共享画布并携带乐观锁版本", async () => {
    const saved = { id: "shared", sceneJson: '{"items":[]}', version: 4 };
    const fetchMock = vi.fn().mockResolvedValue(apiResponse(saved));
    globalThis.fetch = fetchMock;

    await expect(saveSharedCanvas('{"items":[]}', 3)).resolves.toEqual(saved);
    expect(fetchMock).toHaveBeenCalledWith(
      bffUrl("saveSharedCanvas"),
      expect.objectContaining({
        method: "POST",
        body: JSON.stringify({
          args: ['{"items":[]}', 3],
        }),
      }),
    );
  });

  it("后端业务错误转换为 CanvasApiError", async () => {
    const fetchMock = vi.fn().mockResolvedValue(
      new Response(
        JSON.stringify({ ok: false, error: { name: "ApiError", message: "画布版本冲突", status: 400 } }),
        { status: 200, headers: { "Content-Type": "application/json" } },
      ),
    );
    globalThis.fetch = fetchMock;

    const error = await saveSharedCanvas("{}", 1).catch((caught: unknown) => caught);
    expect(error).toBeInstanceOf(CanvasApiError);
    expect((error as CanvasApiError).status).toBe(400);
    expect((error as CanvasApiError).message).toContain("画布版本冲突");
  });

  it("网络不可用时给出友好提示", async () => {
    globalThis.fetch = vi.fn().mockRejectedValue(new TypeError("Failed to fetch"));

    const error = await fetchSharedCanvas().catch((caught: unknown) => caught);
    expect(error).toBeInstanceOf(CanvasApiError);
    expect((error as CanvasApiError).status).toBe(0);
    expect((error as CanvasApiError).message).toBe(
      "无法连接画布服务，请稍后重试",
    );
  });

  it("上传图片使用 multipart 表单", async () => {
    const asset = {
      id: "asset-1",
      fileName: "a.png",
      mimeType: "image/png",
      sizeBytes: 3,
      url: "/api/canvases/assets/asset-1/raw",
    };
    const fetchMock = vi.fn().mockResolvedValue(apiResponse(asset));
    globalThis.fetch = fetchMock;
    const file = new File([new Uint8Array([1, 2, 3])], "a.png", { type: "image/png" });

    await expect(uploadCanvasAsset(file)).resolves.toEqual(asset);
    const [url, init] = fetchMock.mock.calls[0] as [string, RequestInit];
    expect(url).toBe(bffUrl("uploadCanvasAsset"));
    expect(init.method).toBe("POST");
    expect(init.body).toBeInstanceOf(FormData);
    expect((init.body as FormData).get("file_0")).toBeInstanceOf(File);
  });
});
