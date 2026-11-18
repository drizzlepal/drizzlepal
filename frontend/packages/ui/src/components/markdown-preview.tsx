"use client";

import { useEffect, useMemo, useRef } from "react";
import { cn } from "../lib/utils";
import { parseMarkdown } from "../lib/markdown";
import { useAutoTheme } from "../lib/use-auto-theme";
import { markdownStyles } from "../lib/markdown-styles";

export interface MarkdownPreviewProps {
  value: string;
  className?: string;
  theme?: "light" | "dark";
}



export function MarkdownPreview({
  value,
  className,
  theme,
}: MarkdownPreviewProps) {
  // 将 Markdown 正文中写死的后端绝对 URL（如 http://127.0.0.1:9005/api/contents/...）
  // 转换为相对路径，避免浏览器直连后端端口；浏览器基于当前页面域名补全后，
  // 请求会经 Next.js rewrites 代理到后端，不再直连 9005 也不直连 MinIO。
  const gatewayBase = typeof process !== "undefined"
    ? (process.env.NEXT_PUBLIC_GATEWAY_BASE_URL as string | undefined)
    : undefined;
  const html = useMemo(() => {
    let markdown = value;
    if (gatewayBase) {
      const base = gatewayBase.replace(/^https?:\/\//, "");
      const escaped = base.replace(/[.*+?^${}()|[\]\\]/g, "\\$&");
      const regex = new RegExp(`https?://${escaped}`, "g");
      markdown = markdown.replace(regex, "");
    }
    return parseMarkdown(markdown);
  }, [value, gatewayBase]);
  const autoTheme = useAutoTheme();
  const resolvedTheme = theme ?? autoTheme;
  const containerRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    const root = containerRef.current;
    if (!root) return;
    // highlight.js（common 语言包 ~110KB min）按需加载：文章页首屏只需要正文文本，
    // 高亮晚一帧到不影响阅读，但能把这坨解析/执行从首屏主线程预算里挪走。
    const blocks = Array.from(
      root.querySelectorAll<HTMLElement>('pre code[class*="language-"]'),
    );
    let cancelled = false;
    if (blocks.length > 0) {
      void import("highlight.js/lib/common")
        .then(({ default: hljs }) => {
          if (cancelled) return;
          blocks.forEach((el) => {
            const match = /language-(\S+)/.exec(el.className);
            const lang = match?.[1];
            if (lang && hljs.getLanguage(lang)) {
              try {
                el.innerHTML = hljs.highlight(el.textContent ?? "", { language: lang }).value;
                el.classList.add("hljs");
              } catch {
                el.classList.add("plain");
              }
            } else {
              el.classList.add("plain");
            }
          });
        })
        .catch(() => {
          blocks.forEach((el) => el.classList.add("plain"));
        });
    }
    // 没有显式传 theme 时（用户未保存主题设置），以客户端 html 上的 dark class 为准，
    // 即兜底到系统偏好（layout.tsx 的 inline script 已按 prefers-color-scheme 设置 html class）。
    if (theme === undefined) {
      root.className = cn(
        "markdown-body",
        document.documentElement.classList.contains("dark") ? "dark" : "",
        className,
      );
    }
    return () => {
      cancelled = true;
    };
  }, [html, className, theme]);

  return (
    <>
      <style dangerouslySetInnerHTML={{ __html: markdownStyles }} />
      <div
        ref={containerRef}
        className={cn(
          "markdown-body",
          resolvedTheme === "dark" && "dark",
          className,
        )}
        dangerouslySetInnerHTML={{ __html: html }}
        suppressHydrationWarning
      />
    </>
  );
}
