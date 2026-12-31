"use client";

import * as React from "react";

/**
 * 仅年份动态的客户端组件，避免 Next.js 预渲染报错。
 * 其余静态内容保留在服务端组件，最小化水合开销。
 */
export function CopyrightYear() {
  const [year, setYear] = React.useState<number>(new Date().getFullYear());

  React.useEffect(() => {
    // 每年自动更新（极少见场景，主要是防跨年留存）
    const checkYear = () => {
      const current = new Date().getFullYear();
      if (current !== year) setYear(current);
    };
    const timer = setInterval(checkYear, 60 * 60 * 1000);
    return () => clearInterval(timer);
  }, [year]);

  return <span className="font-mono">{year}</span>;
}