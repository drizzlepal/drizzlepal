"use client";

import * as React from "react";

import {
  PageLayoutBody,
} from "@workspace/ui/components/page-layout";

/**
 * 博客页面壳：与全局其他页面共用根 layout 提供的 AppTopNav 顶部导航和页脚，
 * 内容区单独滚动。页头由根 layout 统一提供，此处不再重复渲染。
 */
export function BlogShell({ children }: { children: React.ReactNode }) {
  return (
    <PageLayoutBody>
      <main className="h-full overflow-auto">{children}</main>
    </PageLayoutBody>
  );
}