"use client";

import { toast } from "@workspace/ui/lib/sonner";

// ==================== 错误类型定义 ====================

export interface AppError {
  code: string;
  message: string;
  details?: Record<string, unknown>;
}

export interface ApiErrorResponse {
  success: false;
  error: {
    code: string;
    message: string;
    details?: Record<string, unknown>;
  };
}

// ==================== 错误消息映射 ====================

const ERROR_MESSAGES: Record<string, string> = {
  // 网络错误
  NETWORK_ERROR: "网络连接失败，请检查网络后重试",
  TIMEOUT: "请求超时，请稍后重试",
  CONNECTION_REFUSED: "服务未响应，请稍后重试",

  // 认证错误
  UNAUTHORIZED: "登录已过期，请重新登录",
  FORBIDDEN: "没有权限执行此操作",

  // 业务错误
  NOT_FOUND: "资源不存在",
  ALREADY_EXISTS: "资源已存在",
  VALIDATION_ERROR: "输入数据验证失败",
  INVALID_PARAMETER: "参数无效",

  // 工作流特定错误
  WORKFLOW_NOT_FOUND: "流程定义不存在",
  WORKFLOW_NOT_ENABLED: "流程定义未发布",
  INSTANCE_NOT_FOUND: "运行实例不存在",
  INSTANCE_ALREADY_FINISHED: "运行实例已结束",
  NODE_NOT_FOUND: "节点不存在",
  NODE_NOT_BLOCKED: "节点当前不可审批",

  // 默认
  UNKNOWN: "操作失败，请稍后重试",
};

// ==================== 错误解析 ====================

/**
 * 解析错误为 AppError
 */
export function parseError(error: unknown): AppError {
  // 已经是 AppError
  if (isAppError(error)) {
    return { code: error.code, message: error.message, details: error.details };
  }

  // Axios/Fetch 错误
  if (error && typeof error === "object") {
    const err = error as Record<string, unknown>;

    // 网络错误
    if (err.code === "ECONNABORTED" || err.code === "ETIMEDOUT") {
      return { code: "TIMEOUT", message: "请求超时，请稍后重试" };
    }
    if (err.code === "ECONNREFUSED" || err.code === "ERR_CONNECTION_REFUSED") {
      return { code: "CONNECTION_REFUSED", message: "服务未响应，请稍后重试" };
    }
    if (err.code === "ERR_NETWORK" || !navigator.onLine) {
      return { code: "NETWORK_ERROR", message: "网络连接失败，请检查网络后重试" };
    }

    // HTTP 响应错误
    if (err.response) {
      const response = err.response as { status?: number; data?: ApiErrorResponse };
      if (response.status === 401) {
        return { code: "UNAUTHORIZED", message: "登录已过期，请重新登录" };
      }
      if (response.status === 403) {
        return { code: "FORBIDDEN", message: "没有权限执行此操作" };
      }
      if (response.status === 404) {
        return { code: "NOT_FOUND", message: "资源不存在" };
      }
      if (response.data?.error) {
        const errorData = response.data.error;
        return {
          code: errorData.code || "UNKNOWN",
          message: errorData.message || "Unknown error",
          details: errorData.details,
        };
      }
    }

    // 业务错误
    if (err.code && err.message) {
      return {
        code: String(err.code),
        message: String(err.message),
      };
    }
  }

  // 字符串错误
  if (typeof error === "string") {
    return { code: "UNKNOWN", message: error };
  }

  // 默认
  return { code: "UNKNOWN", message: "操作失败，请稍后重试" };
}

/**
 * 检查是否是 AppError
 */
function isAppError(error: unknown): error is AppError {
  return (
    typeof error === "object" &&
    error !== null &&
    "code" in error &&
    "message" in error
  );
}

// ==================== 错误提示 ====================

/**
 * 显示错误提示
 */
export function showErrorToast(error: unknown, fallbackMessage?: string) {
  const appError = parseError(error);
  toast.error(appError.message || fallbackMessage || "操作失败");
}

/**
 * 显示成功提示
 */
export function showSuccessToast(message: string) {
  toast.success(message);
}

/**
 * 显示信息提示
 */
export function showInfoToast(message: string) {
  toast.info(message);
}

// ==================== 重试机制 ====================

export interface RetryOptions {
  maxRetries?: number;
  retryDelay?: number;
  onRetry?: (attempt: number) => void;
}

/**
 * 带重试的异步操作
 */
export async function withRetry<T>(
  fn: () => Promise<T>,
  options: RetryOptions = {}
): Promise<T> {
  const { maxRetries = 3, retryDelay = 1000, onRetry } = options;

  let lastError: unknown;

  for (let attempt = 0; attempt <= maxRetries; attempt++) {
    try {
      return await fn();
    } catch (error) {
      lastError = error;

      // 检查是否可重试
      const appError = parseError(error);
      const isRetryable = isRetryableError(appError.code);

      if (!isRetryable || attempt >= maxRetries) {
        throw error;
      }

      // 通知重试
      onRetry?.(attempt + 1);

      // 等待后重试
      await new Promise((resolve) => setTimeout(resolve, retryDelay * (attempt + 1)));
    }
  }

  throw lastError;
}

/**
 * 判断错误是否可重试
 */
function isRetryableError(code: string): boolean {
  const retryableCodes = [
    "NETWORK_ERROR",
    "TIMEOUT",
    "CONNECTION_REFUSED",
  ];
  return retryableCodes.includes(code);
}

// ==================== 错误边界包装 ====================

export interface ErrorHandlerOptions {
  showToast?: boolean;
  fallbackMessage?: string;
  onError?: (error: AppError) => void;
}

/**
 * 包装异步操作，统一处理错误
 */
export async function handleError<T>(
  fn: () => Promise<T>,
  options: ErrorHandlerOptions = {}
): Promise<T | null> {
  const { showToast = true, fallbackMessage, onError } = options;

  try {
    return await fn();
  } catch (error) {
    const appError = parseError(error);

    if (showToast) {
      showErrorToast(error, fallbackMessage);
    }

    onError?.(appError);

    return null;
  }
}
