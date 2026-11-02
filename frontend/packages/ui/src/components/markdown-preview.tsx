"use client";

import { useEffect, useMemo, useRef } from "react";
import hljs from "highlight.js/lib/common";
import { cn } from "../lib/utils";
import { parseMarkdown } from "../lib/markdown";
import { useAutoTheme } from "../lib/use-auto-theme";

export interface MarkdownPreviewProps {
  value: string;
  className?: string;
  theme?: "light" | "dark";
}

const baseStyles = `
  .markdown-body {
    font-size: 0.875rem;
    line-height: 1.7;
    color: #24292e;
    overflow-wrap: break-word;
  }
  .markdown-body > :first-child { margin-top: 0; }
  .markdown-body > :last-child { margin-bottom: 0; }
  .markdown-body h1 { font-size: 1.75em; font-weight: 700; margin: 1em 0 0.6em; border-bottom: 0.0625rem solid #eaecef; padding-bottom: 0.3em; }
  .markdown-body h2 { font-size: 1.4em; font-weight: 700; margin: 1.1em 0 0.55em; border-bottom: 0.0625rem solid #eaecef; padding-bottom: 0.3em; }
  .markdown-body h3 { font-size: 1.2em; font-weight: 600; margin: 1em 0 0.5em; }
  .markdown-body h4 { font-size: 1.05em; font-weight: 600; margin: 1em 0 0.5em; }
  .markdown-body h5 { font-size: 0.95em; font-weight: 600; margin: 1em 0 0.5em; }
  .markdown-body h6 { font-size: 0.875em; font-weight: 600; margin: 1em 0 0.5em; color: #6a737d; }
  .markdown-body p { margin: 0 0 1rem; }
  .markdown-body a { color: #0969da; text-decoration: none; }
  .markdown-body a:hover { text-decoration: underline; }
  .markdown-body strong { font-weight: 600; }
  .markdown-body em { font-style: italic; }
  .markdown-body del { text-decoration: line-through; }
  .markdown-body code { padding: 0.2em 0.4em; margin: 0; font-size: 0.85em; background-color: rgba(27,31,35,0.06); border-radius: 0.3125rem; font-family: var(--font-mono), ui-monospace, SFMono-Regular, Menlo, Consolas, monospace; }
  .markdown-body pre { padding: 1rem 1.125rem; overflow: auto; font-size: 0.8rem; line-height: 1.55; background-color: #f6f8fa; border-radius: 0.5rem; margin: 0 0 1rem; }
  .markdown-body pre code { padding: 0; margin: 0; background-color: transparent; border-radius: 0; font-size: 100%; }
  .markdown-body ul, .markdown-body ol { padding-left: 1.5em; margin: 0 0 1rem; }
  .markdown-body li + li { margin-top: 0.25em; }
  .markdown-body li > p { margin-bottom: 0.5rem; }
  .markdown-body ul.task-list { list-style: none; padding-left: 0.125rem; }
  .markdown-body .task-list-item { display: flex; align-items: flex-start; gap: 0.5rem; }
  .markdown-body .task-list-item input[type="checkbox"] { margin-top: 0.25em; accent-color: #0969da; cursor: default; }
  .markdown-body blockquote { padding: 0.125rem 0 0.125rem 1em; color: #57606a; border-left: 0.25em solid #d0d7de; margin: 0 0 1rem; }
  .markdown-body blockquote p { margin-bottom: 0.25rem; }
  .markdown-body hr { height: 0.125rem; padding: 0; margin: 1.5rem 0; background-color: #d0d7de; border: 0; }
  .markdown-body table { border-collapse: collapse; width: 100%; margin: 0 0 1rem; display: block; overflow-x: auto; }
  .markdown-body table th, .markdown-body table td { padding: 0.375rem 0.875rem; border: 0.0625rem solid #d0d7de; }
  .markdown-body table th { font-weight: 600; background-color: #f6f8fa; }
  .markdown-body table tr:nth-child(2n) { background-color: #f6f8fa; }
  .markdown-body img { max-width: 100%; height: auto; border-radius: 0.375rem; }
`;

const darkStyles = `
  .markdown-body.dark { color: #d1d9e0; }
  .markdown-body.dark h1, .markdown-body.dark h2 { border-bottom-color: #30363d; }
  .markdown-body.dark h6 { color: #8d99a6; }
  .markdown-body.dark a { color: #58a6ff; }
  .markdown-body.dark code { background-color: rgba(110,118,129,0.4); }
  .markdown-body.dark pre { background-color: #161b22; }
  .markdown-body.dark blockquote { color: #8d99a6; border-left-color: #30363d; }
  .markdown-body.dark hr { background-color: #30363d; }
  .markdown-body.dark table th, .markdown-body.dark table td { border-color: #30363d; }
  .markdown-body.dark table th { background-color: #161b22; }
  .markdown-body.dark table tr:nth-child(2n) { background-color: #161b22; }
  .markdown-body.dark .task-list-item input[type="checkbox"] { accent-color: #58a6ff; }
`;

const lightCodeStyles = `
  .markdown-body .hljs-comment, .markdown-body .hljs-quote { color: #6a737d; font-style: italic; }
  .markdown-body .hljs-keyword, .markdown-body .hljs-selector-tag, .markdown-body .hljs-meta, .markdown-body .hljs-doctag { color: #cf222e; }
  .markdown-body .hljs-string, .markdown-body .hljs-attr, .markdown-body .hljs-regexp, .markdown-body .hljs-addition { color: #0a3069; }
  .markdown-body .hljs-number, .markdown-body .hljs-literal, .markdown-body .hljs-symbol, .markdown-body .hljs-bullet { color: #0550ae; }
  .markdown-body .hljs-title, .markdown-body .hljs-title.function_, .markdown-body .hljs-section { color: #8250df; }
  .markdown-body .hljs-title.class_, .markdown-body .hljs-type { color: #0550ae; }
  .markdown-body .hljs-built_in, .markdown-body .hljs-variable.language_ { color: #953800; }
  .markdown-body .hljs-variable, .markdown-body .hljs-template-variable, .markdown-body .hljs-params { color: #24292e; }
  .markdown-body .hljs-attribute, .markdown-body .hljs-property { color: #0550ae; }
  .markdown-body .hljs-name, .markdown-body .hljs-tag { color: #116329; }
  .markdown-body .hljs-selector-id, .markdown-body .hljs-selector-class { color: #8250df; }
  .markdown-body .hljs-emphasis { font-style: italic; }
  .markdown-body .hljs-strong { font-weight: 600; }
  .markdown-body .hljs-deletion { color: #82071e; }
  .markdown-body .hljs-link, .markdown-body .hljs-link:hover { text-decoration: underline; }
`;

const darkCodeStyles = `
  .markdown-body.dark .hljs-comment, .markdown-body.dark .hljs-quote { color: #8d99a6; font-style: italic; }
  .markdown-body.dark .hljs-keyword, .markdown-body.dark .hljs-selector-tag, .markdown-body.dark .hljs-meta, .markdown-body.dark .hljs-doctag { color: #ff7b72; }
  .markdown-body.dark .hljs-string, .markdown-body.dark .hljs-attr, .markdown-body.dark .hljs-regexp, .markdown-body.dark .hljs-addition { color: #a5d6ff; }
  .markdown-body.dark .hljs-number, .markdown-body.dark .hljs-literal, .markdown-body.dark .hljs-symbol, .markdown-body.dark .hljs-bullet { color: #79c0ff; }
  .markdown-body.dark .hljs-title, .markdown-body.dark .hljs-title.function_, .markdown-body.dark .hljs-section { color: #d2a8ff; }
  .markdown-body.dark .hljs-title.class_, .markdown-body.dark .hljs-type { color: #79c0ff; }
  .markdown-body.dark .hljs-built_in, .markdown-body.dark .hljs-variable.language_ { color: #ffa657; }
  .markdown-body.dark .hljs-variable, .markdown-body.dark .hljs-template-variable, .markdown-body.dark .hljs-params { color: #ffa657; }
  .markdown-body.dark .hljs-attribute, .markdown-body.dark .hljs-property { color: #79c0ff; }
  .markdown-body.dark .hljs-name, .markdown-body.dark .hljs-tag { color: #7ee787; }
  .markdown-body.dark .hljs-selector-id, .markdown-body.dark .hljs-selector-class { color: #d2a8ff; }
  .markdown-body.dark .hljs-emphasis { font-style: italic; }
  .markdown-body.dark .hljs-strong { font-weight: 600; }
  .markdown-body.dark .hljs-deletion { color: #ffa198; }
  .markdown-body.dark .hljs-link, .markdown-body.dark .hljs-link:hover { text-decoration: underline; }
`;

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
    root.querySelectorAll<HTMLElement>('pre code[class*="language-"]').forEach((el) => {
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
    // 没有显式传 theme 时（用户未保存主题设置），以客户端 html 上的 dark class 为准，
    // 即兜底到系统偏好（layout.tsx 的 inline script 已按 prefers-color-scheme 设置 html class）。
    if (theme === undefined) {
      root.className = cn(
        "markdown-body",
        document.documentElement.classList.contains("dark") ? "dark" : "",
        className,
      );
    }
  }, [html, className, theme]);

  return (
    <>
      <style dangerouslySetInnerHTML={{ __html: baseStyles + lightCodeStyles + darkStyles + darkCodeStyles }} />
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
