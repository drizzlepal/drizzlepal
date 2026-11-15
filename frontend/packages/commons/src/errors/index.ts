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

/** 判断错误是否由认证失败/令牌过期导致。 */
export function isAuthError(error: unknown): boolean {
  if (error instanceof ApiError) {
    return error.status === 401 || error.message === TOKEN_INVALID_MESSAGE;
  }
  if (error instanceof Error) {
    return error.message === TOKEN_INVALID_MESSAGE;
  }
  if (error && typeof error === "object" && "message" in error) {
    const message = (error as { message?: unknown }).message;
    return typeof message === "string" && message === TOKEN_INVALID_MESSAGE;
  }
  return false;
}

export function getErrorMessage(error: unknown, fallback = "操作失败"): string {
  if (error instanceof Error) {
    if (error.message) return error.message;
    return fallback;
  }
  if (error && typeof error === "object" && "message" in error) {
    const message = (error as { message?: unknown }).message;
    if (typeof message === "string" && message) return message;
  }
  return fallback;
}
