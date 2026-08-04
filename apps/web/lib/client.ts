// Axios client with unified request/response interceptors

import axios, {
  AxiosError,
  AxiosResponse,
  InternalAxiosRequestConfig,
} from "axios";
import { toast } from "@workspace/ui/lib/sonner";

function generateRequestId(): string {
  if (typeof crypto !== "undefined" && typeof crypto.randomUUID === "function") {
    return crypto.randomUUID();
  }
  return "xxxxxxxx-xxxx-4xxx-yxxx-xxxxxxxxxxxx".replace(/[xy]/g, (c) => {
    const r = (Math.random() * 16) | 0;
    const v = c === "x" ? r : (r & 0x3) | 0x8;
    return v.toString(16);
  });
}

/**
 * API Base URL - configure based on environment
 */
const API_BASE_URL = process.env.NEXT_PUBLIC_API_URL || "/api";

/**
 * Request timeout in milliseconds
 */
const REQUEST_TIMEOUT = 10000;

/**
 * Create axios instance with default config
 */
const axiosClient = axios.create({
  baseURL: API_BASE_URL,
  timeout: REQUEST_TIMEOUT,
  headers: {
    "Content-Type": "application/json",
  },
});

/**
 * Request interceptor
 * - Add auth token
 * - Set request ID for tracing
 * - Log request in development
 */
axiosClient.interceptors.request.use(
  (config: InternalAxiosRequestConfig) => {
    // Add auth token if available
    const token =
      typeof window !== "undefined" ? localStorage.getItem("authToken") : null;
    if (token && config.headers) {
      config.headers.Authorization = `Bearer ${token}`;
    }

    // Add request ID for tracing
    if (config.headers) {
      config.headers["X-Request-ID"] = generateRequestId();
    }

    // Development logging
    if (process.env.NODE_ENV === "development") {
      console.log(`[REQUEST] ${config.method?.toUpperCase()} ${config.url}`);
    }

    return config;
  },
  (error: AxiosError) => {
    console.error("[REQUEST ERROR]", error.message);
    return Promise.reject(error);
  },
);

/**
 * Response interceptor
 * - Handle global errors with toast notifications
 * - Transform response data
 * - Log response in development
 */
axiosClient.interceptors.response.use(
  (response: AxiosResponse) => {
    // Development logging
    if (process.env.NODE_ENV === "development") {
      console.log(`[RESPONSE] ${response.status} ${response.config.url}`);
    }

    // Handle WebResponse wrapper format from backend
    const { data } = response;
    if (data && typeof data === "object" && "success" in data) {
      // Business error: HTTP 200 but success: false
      if (data.success === false) {
        const error = new AxiosError(
          data.message || "请求失败",
          "ERR_BUSINESS_ERROR",
          response.config,
          undefined,
          response
        );
        return Promise.reject(error);
      }

      // Success: unwrap data.data
      if (data.success === true && "data" in data) {
        return { ...response, data: data.data };
      }
    }

    return response;
  },
  (error: AxiosError<{ message?: string; code?: string }>) => {
    // Handle different error types with toast notifications
    // No response received
    if (!error.response) {
      if (error.request) {
        toast.warning("网络错误", {
          description: "无法连接到服务器，请检查网络",
          duration: 4000,
        });
      } else {
        toast.error("请求错误", {
          description: error.message,
          duration: 3000,
        });
      }
      return Promise.reject(error);
    }

    const { status, data } = error.response;
    const message = data?.message || "请求失败";

    // Handle business errors (success: false from backend)
    if (error.code === "ERR_BUSINESS_ERROR") {
      toast.error("业务错误", {
        description: message,
        duration: 3000,
      });
    } else if (status) {
      switch (status) {
        case 401:
          toast.error("登录已过期", {
            description: "请重新登录",
            duration: 4000,
          });
          if (typeof window !== "undefined") {
            localStorage.removeItem("authToken");
          }
          break;
        case 403:
          toast.error("无权限访问", {
            description: message,
            duration: 3000,
          });
          break;
        case 404:
          toast.warning("资源未找到", {
            description: message,
            duration: 3000,
          });
          break;
        case 500:
          toast.error("服务器错误", {
            description: "请稍后重试",
            duration: 4000,
          });
          break;
        default:
          toast.error("请求失败", {
            description: message,
            duration: 3000,
          });
      }
    }

    return Promise.reject(error);
  },
);

export { axiosClient };
export type { AxiosResponse, AxiosError };
