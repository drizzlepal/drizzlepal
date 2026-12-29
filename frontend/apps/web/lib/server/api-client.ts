// 客户端/服务端同构的 API 中间件代理：把领域 API 调用转发给单个 Server Action
//（lib/server/api-actions.ts），并在调用方拿到结果前把错误信封还原为 ApiError。
// 调用方看到的仍是正常的 Promise<T> / reject(ApiError) 语义。

import { ApiError } from "@workspace/commons/errors";

import { invokeServerApi } from "./api-actions";
import type { SerializedApiError } from "./api-action-types";

function deserializeApiError(payload: SerializedApiError): ApiError {
  const error = new ApiError(payload.message, payload.status);
  if (payload.name) error.name = payload.name;
  return error;
}

/**
 * 为某个 API scope 生成客户端代理对象：
 * - 浏览器侧：调用统一 Server Action，并把错误信封还原为带真实 message/status 的 ApiError；
 * - 服务端（RSC/Route Handler）：直接调用同一个入口函数，保持原抛错语义，便于
 *   error.tsx / isAuthError() 等逻辑继续工作。
 */
export function createServerApiClient<T extends object>(scope: string): T {
  return new Proxy({} as T, {
    get(_target, property) {
      if (typeof property !== "string") return undefined;
      return async (...args: unknown[]) => {
        const result = await invokeServerApi(scope, property, args);
        if (!result.ok) {
          throw deserializeApiError(result.error);
        }
        return result.value;
      };
    },
  });
}
