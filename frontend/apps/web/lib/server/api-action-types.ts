// Shared wire types for the centralized Server Action middleware.

/** 可跨 Server Action 边界传递的错误结构。 */
export interface SerializedApiError {
  name: string;
  message: string;
  status?: number;
}

/** Server Action 统一返回结构：成功返回数据，失败返回可序列化错误。 */
export type ApiActionResult<T = unknown> =
  | { ok: true; value: T }
  | { ok: false; error: SerializedApiError };
