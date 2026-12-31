// 集中式 Server Action 中间件。
//
// 生产环境 React 会对 Server Action 抛出的异常做脱敏（React error #441），
// 因此预期内的业务错误不能直接 throw 跨过 Server Action 边界。这里把全部
// 服务端 API 收口到单个 `"use server"` 入口：统一 catch、序列化为普通返回值，
// 由客户端侧的 api-client 还原为 ApiError。这样所有调用方都无需改动。

"use server";

import { unstable_rethrow } from "next/navigation";

import type { ApiActionResult, SerializedApiError } from "./api-action-types";
import { serverApiRegistry } from "./api-registry";

function serializeApiError(error: unknown): SerializedApiError {
  if (error instanceof Error) {
    const status = (error as Error & { status?: unknown }).status;
    return {
      name: error.name || "Error",
      message: error.message || "操作失败",
      ...(typeof status === "number" ? { status } : {}),
    };
  }
  if (typeof error === "string" && error) {
    return { name: "Error", message: error };
  }
  return { name: "Error", message: "操作失败" };
}

/**
 * 统一入口：按 `scope` + `method` 调用服务端 API 实现。
 *
 * - 正常返回：`{ ok: true, value }`
 * - 业务异常：`{ ok: false, error }`，不跨越 Server Action 边界 throw
 * - Next.js 框架控制异常（redirect/notFound 等）：原样重新抛出
 */
export async function invokeServerApi(
  scope: string,
  method: string,
  args: unknown[],
): Promise<ApiActionResult> {
  try {
    const handlers = serverApiRegistry[scope];
    const handler = handlers?.[method];
    if (typeof handler !== "function") {
      return {
        ok: false,
        error: {
          name: "ApiError",
          message: `未知的服务端接口: ${scope}.${method}`,
          status: 404,
        },
      };
    }

    const value = await (handler as (...input: unknown[]) => Promise<unknown>)(
      ...args,
    );
    return { ok: true, value };
  } catch (error) {
    // 保留 redirect()/notFound() 等框架控制流，其余异常统一转为可序列化结果。
    unstable_rethrow?.(error);
    return { ok: false, error: serializeApiError(error) };
  }
}
