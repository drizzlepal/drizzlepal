"use client";

// ResumeFileViewer 的 SSR 安全外壳。
//
// react-pdf 引入的 pdf.js（web/ui_utils.js）在模块求值期读取 document，
// 服务端没有 document 会直接崩溃（"document is not defined"），并且它经
// components/index.ts 的 barrel 被标签管理等页面拖进 SSR 模块图，导致整页
// 降级为纯客户端渲染。因此拆成两层：
// 1. 本文件是外壳，SSR 阶段只渲染占位，不触发 react-pdf 的模块求值；
// 2. resume-pdf-viewer.tsx 才真正引入 react-pdf，仅在客户端挂载后按需加载。

import * as React from "react";
import type { ResumeFileViewerProps } from "./resume-pdf-viewer";

const ResumePdfViewer = React.lazy(() =>
  import("./resume-pdf-viewer").then((mod) => ({ default: mod.ResumePdfViewer })),
);

const LOADING = (
  <div className="flex items-center justify-center h-64">加载中…</div>
);

export type { ResumeFileViewerProps };

export function ResumeFileViewer(props: ResumeFileViewerProps) {
  const [mounted, setMounted] = React.useState(false);

  React.useEffect(() => {
    setMounted(true);
  }, []);

  if (!mounted) {
    return LOADING;
  }

  return (
    <React.Suspense fallback={LOADING}>
      <ResumePdfViewer {...props} />
    </React.Suspense>
  );
}
