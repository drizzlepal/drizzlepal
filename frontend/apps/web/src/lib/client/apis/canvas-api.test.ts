import { afterEach, describe, expect, it, vi } from "vitest";

import {
  CanvasApiError,
  fetchSharedCanvas,
  saveSharedCanvas,
  SHARED_CANVAS_PATH,
  uploadCanvasAsset,
} from "@/lib/client/apis/canvas-api";

function jsonResponse(body: unknown, status = 200): Response {
  return new Response(JSON.stringify(body), {
    status,
    headers: { "Content-Type": "application/json" },
  });
}

describe("canvas-api", () => {
  afterEach(() => {
    vi.restoreAllMocks();
    vi.unstubAllGlobals();
  });

  it("读取共享画布", async () => {
    const document = { id: "shared", sceneJson: "{}", version: 3 };
    const fetchMock = vi.fn().mockResolvedValue(jsonResponse(document));
    vi.stubGlobal("fetch", fetchMock);

    await expect(fetchSharedCanvas()).resolves.toEqual(document);
    expect(fetchMock).toHaveBeenCalledWith(SHARED_CANVAS_PATH, { cache: "no-store" });
  });

  it("写入共享画布并携带乐观锁版本", async () => {
    const saved = { id: "shared", sceneJson: '{"items":[]}', version: 4 };
    const fetchMock = vi.fn().mockResolvedValue(jsonResponse(saved));
    vi.stubGlobal("fetch", fetchMock);

    await expect(saveSharedCanvas('{"items":[]}', 3)).resolves.toEqual(saved);
    expect(fetchMock).toHaveBeenCalledWith(SHARED_CANVAS_PATH, {
      method: "PUT",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ sceneJson: '{"items":[]}', expectedVersion: 3 }),
      cache: "no-store",
    });
  });

  it("后端错误信息转换为 CanvasApiError", async () => {
    const fetchMock = vi.fn().mockResolvedValue(
      jsonResponse({ message: "画布版本冲突: shared，期望版本 1，当前版本 2" }, 400),
    );
    vi.stubGlobal("fetch", fetchMock);

    const error = await saveSharedCanvas("{}", 1).catch((caught: unknown) => caught);
    expect(error).toBeInstanceOf(CanvasApiError);
    expect((error as CanvasApiError).status).toBe(400);
    expect((error as CanvasApiError).message).toContain("画布版本冲突");
  });

  it("网络不可用时给出友好提示", async () => {
    vi.stubGlobal("fetch", vi.fn().mockRejectedValue(new TypeError("Failed to fetch")));

    await expect(fetchSharedCanvas()).rejects.toMatchObject({
      name: "CanvasApiError",
      status: 0,
      message: "无法连接画布服务，请稍后重试",
    });
  });

  it("上传图片使用 multipart 表单", async () => {
    const asset = {
      id: "asset-1",
      fileName: "a.png",
      mimeType: "image/png",
      sizeBytes: 3,
      url: "/api/canvases/assets/asset-1/raw",
    };
    const fetchMock = vi.fn().mockResolvedValue(jsonResponse(asset));
    vi.stubGlobal("fetch", fetchMock);
    const file = new File([new Uint8Array([1, 2, 3])], "a.png", { type: "image/png" });

    await expect(uploadCanvasAsset(file)).resolves.toEqual(asset);
    const [url, init] = fetchMock.mock.calls[0] as [string, RequestInit];
    expect(url).toBe("/api/canvases/assets");
    expect(init.method).toBe("POST");
    expect(init.body).toBeInstanceOf(FormData);
    expect((init.body as FormData).get("file")).toBeInstanceOf(File);
  });
});
