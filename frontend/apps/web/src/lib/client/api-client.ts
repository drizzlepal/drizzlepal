// 客户端/服务端同构的 API 中间件代理：
// - 浏览器侧：通过同源 Route Handler `/api/bff/[scope]/[method]` 调用服务端
//   API 实现（浏览器 → proxy.ts → Route Handler → 9005），并把错误信封还原为 ApiError；
// - 服务端（RSC/Route Handler）：直接调用 invokeServerApi，保持原抛错语义。
//
// 调用方看到的仍是正常的 Promise<T> / reject(ApiError) 语义。

import { ApiError } from "@workspace/commons/errors";

import { buildRpcRequest } from "../utils/rpc-codec";
import { invokeServerApi } from "../server/api/api-actions";
import type { ApiActionResult, SerializedApiError } from "../server/api/api-action-types";

function deserializeApiError(payload: SerializedApiError): ApiError {
  const error = new ApiError(payload.message, payload.status);
  if (payload.name) error.name = payload.name;
  return error;
}

async function callServerApiInBrowser(
  scope: string,
  method: string,
  args: unknown[],
): Promise<unknown> {
  const { body, contentType } = buildRpcRequest(args);
  const headers: Record<string, string> = {};
  if (contentType) {
    headers["Content-Type"] = contentType;
  }

  let response: Response;
  try {
    response = await fetch(
      `/api/bff/${encodeURIComponent(scope)}/${encodeURIComponent(method)}`,
      {
        method: "POST",
        headers,
        body,
        credentials: "include",
        cache: "no-store",
      },
    );
  } catch (error) {
    throw new ApiError(error instanceof Error ? error.message : "请求失败");
  }

  let result: ApiActionResult;
  try {
    result = (await response.json()) as ApiActionResult;
  } catch {
    throw new ApiError(`请求失败 (${response.status})`, response.status);
  }

  if (!result || typeof result !== "object" || typeof result.ok !== "boolean") {
    throw new ApiError(`请求失败 (${response.status})`, response.status);
  }
  if (!result.ok) {
    throw deserializeApiError(result.error);
  }
  return result.value;
}

/**
 * 为某个 API scope 生成客户端代理对象。
 */
export function createServerApiClient<T extends object>(scope: string): T {
  return new Proxy({} as T, {
    get(_target, property) {
      if (typeof property !== "string") return undefined;
      return async (...args: unknown[]) => {
        if (typeof window !== "undefined") {
          return callServerApiInBrowser(scope, property, args);
        }
        const result = await invokeServerApi(scope, property, args);
        if (!result.ok) {
          throw deserializeApiError(result.error);
        }
        return result.value;
      };
    },
  });
}
