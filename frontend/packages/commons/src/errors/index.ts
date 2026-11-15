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

/**
 * 判断错误是否由认证失败/令牌过期导致。
 *
 * Server Action 跨边界序列化会丢失 `instanceof ApiError` 信息，且 `serverFetch`
 * 的错误消息可能带 `[traceId: ...]` 后缀，因此这里按鸭子类型读取 `status`/
 * `message`，并用 `includes` 容忍后缀（该提示语足够特定，误报风险可忽略）。
 */
export function isAuthError(error: unknown): boolean {
  const status = (error as { status?: unknown } | null)?.status;
  if (status === 401) {
    return true;
  }
  let message = "";
  if (error instanceof Error) {
    message = error.message;
  } else if (error && typeof error === "object" && "message" in error) {
    const raw = (error as { message?: unknown }).message;
    if (typeof raw === "string") {
      message = raw;
    }
  }
  return message.includes(TOKEN_INVALID_MESSAGE);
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
