// Shared error helpers

export class ApiError extends Error {
  readonly status?: number;

  constructor(message: string, status?: number) {
    super(message);
    this.name = "ApiError";
    this.status = status;
  }
}

/** 后端返回的“无效/过期令牌”提示语，与后端 `GlobalExceptionHandler` 及
 * `serverFetch` 的 `TOKEN_INVALID_MESSAGE` 保持一致。 */
export const TOKEN_INVALID_MESSAGE = "当前用户不存在或访问令牌无效";

function readErrorMessage(error: unknown): string {
  if (error instanceof Error) {
    return error.message;
  }
  if (error && typeof error === "object" && "message" in error) {
    const message = (error as { message?: unknown }).message;
    if (typeof message === "string") return message;
  }
  return "";
}

/** 读取错误状态码（ApiError 或跨边界还原后的普通错误对象）。 */
export function getErrorStatus(error: unknown): number | undefined {
  if (error && typeof error === "object" && "status" in error) {
    const status = (error as { status?: unknown }).status;
    if (typeof status === "number") return status;
  }
  return undefined;
}

/**
 * 判断错误是否由认证失败/令牌过期导致。
 *
 * Server Action 中间件会还原 ApiError（带真实 message/status），这里按
 * 鸭子类型读取 `status`/`message`，并用 `includes` 容忍 `[traceId: ...]` 后缀。
 */
export function isAuthError(error: unknown): boolean {
  const status = getErrorStatus(error);
  if (status === 401) {
    return true;
  }
  const message = readErrorMessage(error);
  return message.includes(TOKEN_INVALID_MESSAGE);
}

export function getErrorMessage(error: unknown, fallback = "操作失败"): string {
  const message = readErrorMessage(error);
  if (message) return message;
  return fallback;
}
