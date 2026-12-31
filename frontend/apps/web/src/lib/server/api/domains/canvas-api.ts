// Canvas API - composition root for the shared canvas domain.
// Binds the canvas HTTP contract to the Next.js server transport (serverFetch).
//
// Endpoints:
//   GET    /api/canvases/shared        -> CanvasDocument
//   PUT    /api/canvases/shared        -> CanvasDocument
//   POST   /api/canvases/assets        -> CanvasAsset

import { serverFetch } from "../../http/fetch";

export interface CanvasDocument {
  id: string;
  sceneJson: string;
  version: number;
  createdAt?: string;
  updatedAt?: string;
}

export interface CanvasAsset {
  id: string;
  fileName: string;
  mimeType: string;
  sizeBytes: number;
  url: string;
}

/** 读取共享画布内容（GET /api/canvases/shared）。 */
export async function fetchSharedCanvas(): Promise<CanvasDocument> {
  return serverFetch<CanvasDocument>("/api/canvases/shared");
}

/** 写入共享画布内容（带乐观锁版本，PUT /api/canvases/shared）。 */
export async function saveSharedCanvas(
  sceneJson: string,
  expectedVersion: number,
): Promise<CanvasDocument> {
  return serverFetch<CanvasDocument>("/api/canvases/shared", {
    method: "PUT",
    body: JSON.stringify({ sceneJson, expectedVersion }),
  });
}

/** 上传画布图片到对象存储（POST /api/canvases/assets）。 */
export async function uploadCanvasAsset(file: File): Promise<CanvasAsset> {
  const form = new FormData();
  form.append("file", file, file.name || "image");
  return serverFetch<CanvasAsset>("/api/canvases/assets", {
    method: "POST",
    body: form,
  });
}
