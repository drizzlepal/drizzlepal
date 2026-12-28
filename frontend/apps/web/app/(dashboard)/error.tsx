"use client";

import { useEffect } from "react";
import { useRouter } from "next/navigation";

/** 仓库统一的“无效/过期令牌”提示语，与后端及 serverFetch 保持一致。 */
const TOKEN_INVALID_MESSAGE = "当前用户不存在或访问令牌无效";

interface DashboardErrorProps {
  error: Error & { status?: number };
  reset: () => void;
}

/**
 * 仪表盘段全局错误边界。
 *
 * 捕获 app/(dashboard) 下所有服务器组件抛出的错误（如 fetchMessages 抛出的 403 权限错误），
 * 统一渲染友好的错误 UI，避免每个页面都要写 try/catch。
 *
 * - 401 / 令牌无效：重定向到登录页
 * - 403 / 无权访问资源：显示“当前角色无权访问”提示，并提供返回按钮
 * - 其他错误：显示错误信息 + 重试按钮
 *
 * 注意：error.tsx 仅替换出错的路由段（page.tsx），DashboardLayout（侧边栏等）保持不变。
 */
export default function DashboardError({
  error,
  reset,
}: DashboardErrorProps) {
  const router = useRouter();
  const status = error.status;
  const message = error.message || "";
  const isAuthError =
    status === 401 || message.includes(TOKEN_INVALID_MESSAGE);
  const isPermissionError = status === 403 || message.includes("无权访问资源");

  // 认证错误：重定向到登录页
  useEffect(() => {
    if (isAuthError) {
      router.push("/login?reason=expired");
    }
  }, [isAuthError, router]);

  if (isAuthError) {
    return null;
  }

  // 权限错误：显示友好的无权访问页面
  if (isPermissionError) {
    return (
      <div className="h-full flex items-center justify-center bg-background">
        <div className="max-w-md p-6">
          <h2 className="text-lg font-semibold text-foreground mb-2">
            无权访问此页面
          </h2>
          <p className="text-sm text-muted-foreground mb-4">
            当前角色没有访问此页面所需的权限。请联系管理员，在【角色管理】中
            为角色勾选对应的 API 权限后重新登录。
          </p>
          <button
            onClick={() => router.back()}
            className="inline-flex items-center gap-1 px-3 py-1.5 text-sm font-medium rounded-md border border-input bg-background hover:bg-accent text-foreground transition-colors"
          >
            ← 返回上一页
          </button>
        </div>
      </div>
    );
  }

  // 其他错误：显示错误信息 + 重试
  return (
    <div className="h-full flex items-center justify-center bg-background">
      <div className="max-w-md p-6">
        <h2 className="text-lg font-semibold text-foreground mb-2">
          加载失败
        </h2>
        <p className="text-sm text-muted-foreground mb-4">
          {message || "未知错误，请稍后再试。"}
        </p>
        <button
          onClick={() => reset()}
          className="inline-flex items-center gap-1 px-3 py-1.5 text-sm font-medium rounded-md border border-input bg-background hover:bg-accent text-foreground transition-colors"
        >
          ↻ 重试
        </button>
      </div>
    </div>
  );
}
