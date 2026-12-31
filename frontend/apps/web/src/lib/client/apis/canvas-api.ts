// 共享无限画布浏览器端接口封装。
//
// 所有接口都面向全局唯一的共享画布 `shared`，任何访客都可以读取与写入，
// 不依赖登录态与权限头；通过 /api/bff/canvas/* → Route Handler → 后端，
// 与其他业务域走同一套拦截链路。

import { ApiError } from "@workspace/commons/errors";

import { createServerApiClient } from "../api-client";

const api = createServerApiClient<
  typeof import("../../server/api/domains/canvas-api")
>("canvas");

async function wrap<T>(call: () => Promise<T>): Promise<T> {
  try {
    return await call();
  } catch (error) {
    if (error instanceof ApiError) {
      throw new CanvasApiError(error.message, error.status ?? 0);
    }
    // fetch 等网络层错误（TypeError）：统一给出友好中文提示
    throw new CanvasApiError("无法连接画布服务，请稍后重试", 0);
  }
}

/** 读取共享画布内容。 */
export async function fetchSharedCanvas(): Promise<CanvasDocument> {
  return wrap(() => api.fetchSharedCanvas());
}

/** 写入共享画布内容（带乐观锁版本）。 */
export async function saveSharedCanvas(
  sceneJson: string,
  expectedVersion: number,
): Promise<CanvasDocument> {
  return wrap(() => api.saveSharedCanvas(sceneJson, expectedVersion));
}

/** 上传画布图片到对象存储，返回可由浏览器加载的代理地址。 */
export async function uploadCanvasAsset(file: File): Promise<CanvasAsset> {
  return wrap(() => api.uploadCanvasAsset(file));
}

import type { CanvasDocument, CanvasAsset } from "../../server/api/domains/canvas-api";

export type { CanvasDocument, CanvasAsset };

export class CanvasApiError extends Error {
  readonly status: number;

  constructor(message: string, status: number) {
    super(message);
    this.name = "CanvasApiError";
    this.status = status;
  }
}
