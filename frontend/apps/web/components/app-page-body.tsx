"use client";

import * as React from "react";
import { usePathname } from "next/navigation";
import { PageLayoutBody } from "@workspace/ui/components/page-layout";

/**
 * 使用「固定视口中段」的例外：这些页面是长文阅读页，
 * 需要内容自然撑开、整页滚动（不能把中段锁成视口高度，否则阅读区变成内部滚动）。
 */
const NATURAL_FLOW_PATTERNS: RegExp[] = [
  /^\/$/, // 首页
  /^\/article\//, // 文章详情
  /^\/blog\//, // 博客详情
  /^\/share\//, // 内容分享页（同为长文阅读）
];

/**
 * 页面中段容器。
 *
 * 除长文阅读页外，统一挂 `dp-page-middle`：让 middle 只占「视口剩余高度」并在内部滚动，
 * 内部的 `h-full` / `min-h-0` / 独立滚动区（侧边栏标签树、表格等）才拿得到确定高度。
 */
export function AppPageBody({ children }: { children: React.ReactNode }) {
  const pathname = usePathname() ?? "/";
  const isNaturalFlow = NATURAL_FLOW_PATTERNS.some((pattern) =>
    pattern.test(pathname),
  );

  return (
    <PageLayoutBody className={isNaturalFlow ? undefined : "dp-page-middle"}>
      {children}
    </PageLayoutBody>
  );
}
