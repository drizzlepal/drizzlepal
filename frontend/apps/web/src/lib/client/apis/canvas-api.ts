/**
 * 共享无限画布浏览器端接口封装。
 *
 * 所有接口都面向全局唯一的共享画布 `shared`，任何访客都可以读取与写入，
 * 不依赖登录态与权限头；浏览器直接经 Next.js rewrite 代理到网关。
 */

import { fetchWithAuthRefresh } from "../fetch-with-auth-refresh";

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

export const SHARED_CANVAS_PATH = "/api/canvases/shared";

export class CanvasApiError extends Error {
  readonly status: number;

  constructor(message: string, status: number) {
    super(message);
    this.name = "CanvasApiError";
    this.status = status;
  }
}

async function readErrorMessage(response: Response): Promise<string> {
  const text = await response.text().catch(() => "");
  if (!text) return `请求失败 (${response.status})`;
  try {
    const payload = JSON.parse(text) as { message?: string };
    if (payload && typeof payload.message === "string" && payload.message) {
      return payload.message;
    }
  } catch {
    // 非 JSON 错误体直接使用原文
  }
  return text;
}

async function requestJson<T>(url: string, init?: RequestInit): Promise<T> {
  let response: Response;
  try {
    response = await fetchWithAuthRefresh(url, { cache: "no-store", ...init });
  } catch {
    throw new CanvasApiError("无法连接画布服务，请稍后重试", 0);
  }
  if (!response.ok) {
    throw new CanvasApiError(await readErrorMessage(response), response.status);
  }
  return (await response.json()) as T;
}

/** 读取共享画布内容。 */
export function fetchSharedCanvas(): Promise<CanvasDocument> {
  return requestJson<CanvasDocument>(SHARED_CANVAS_PATH);
}

/** 写入共享画布内容（带乐观锁版本）。 */
export function saveSharedCanvas(
  sceneJson: string,
  expectedVersion: number,
): Promise<CanvasDocument> {
  return requestJson<CanvasDocument>(SHARED_CANVAS_PATH, {
    method: "PUT",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ sceneJson, expectedVersion }),
  });
}

/** 上传画布图片到对象存储，返回可由浏览器加载的代理地址。 */
export function uploadCanvasAsset(file: File): Promise<CanvasAsset> {
  const form = new FormData();
  form.append("file", file, file.name || "image");
  return requestJson<CanvasAsset>("/api/canvases/assets", {
    method: "POST",
    body: form,
  });
}
