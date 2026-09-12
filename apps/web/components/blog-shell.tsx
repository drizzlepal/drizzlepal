"use client";

import * as React from "react";
import {
  PageLayout,
  PageLayoutBody,
  PageLayoutHeader,
} from "@workspace/ui/components/page-layout";
import { AppTopNav } from "@/components/app-top-nav";

/**
 * 博客页面壳：与全局其他页面共用 AppTopNav 顶部导航和 PageLayout 骨架，
 * 未登录时导航项自动隐藏（AppTopNav 内部处理），内容区单独滚动。
 */
export function BlogShell({ children }: { children: React.ReactNode }) {
  return (
    <PageLayout className="h-screen">
      <PageLayoutHeader inset={false} className="border-b-0">
        <AppTopNav />
      </PageLayoutHeader>
      <PageLayoutBody>
        <main className="h-full overflow-auto">{children}</main>
      </PageLayoutBody>
    </PageLayout>
  );
}