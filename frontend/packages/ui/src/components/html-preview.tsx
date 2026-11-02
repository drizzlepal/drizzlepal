"use client";

import { useMemo } from "react";
import { cn } from "../lib/utils";
import { useAutoTheme } from "../lib/use-auto-theme";

export interface HtmlPreviewProps {
  value: string;
  theme?: "light" | "dark";
  className?: string;
}

function buildDoc(body: string, dark: boolean): string {
  return `<!doctype html>
<html class="${dark ? "dark" : ""}">
<head>
<meta charset="utf-8" />
<style>
  :root { color-scheme: light; }
  html.dark { color-scheme: dark; }
  body {
    margin: 0;
    padding: 1.25rem;
    font-family: system-ui, -apple-system, sans-serif;
    font-size: 0.875rem;
    line-height: 1.7;
    color: #24292e;
    background: #ffffff;
  }
  html.dark body { color: #d1d9e0; background: #0d1117; }
  a { color: #0969da; }
  html.dark a { color: #58a6ff; }
  pre, code { font-family: ui-monospace, SFMono-Regular, Menlo, Consolas, monospace; }
  pre { background: #f6f8fa; padding: 0.875rem; border-radius: 0.5rem; overflow: auto; }
  html.dark pre { background: #161b22; }
  img { max-width: 100%; height: auto; }
  video { max-width: 100%; }
  table { border-collapse: collapse; width: 100%; }
  th, td { border: 0.0625rem solid #d0d7de; padding: 0.375rem 0.875rem; }
  html.dark th, html.dark td { border-color: #30363d; }
  blockquote { border-left: 0.25em solid #d0d7de; margin-left: 0; padding-left: 1em; color: #57606a; }
  html.dark blockquote { border-color: #30363d; color: #8d99a6; }
  hr { border: 0; height: 0.125rem; background: #d0d7de; }
  html.dark hr { background: #30363d; }
  h1, h2 { border-bottom: 0.0625rem solid #eaecef; padding-bottom: 0.3em; }
  html.dark h1, html.dark h2 { border-color: #30363d; }
  ul, ol { padding-left: 1.5em; }
</style>
</head>
<body>${body}</body>
</html>`;
}

/**
 * Sandboxed HTML preview. Renders arbitrary HTML inside a sandboxed iframe
 * so scripts inside the content cannot escape into the host page.
 */
export function HtmlPreview({ value, theme, className }: HtmlPreviewProps) {
  const autoTheme = useAutoTheme();
  const resolvedTheme = theme ?? autoTheme;
  // 将正文中写死的后端绝对 URL 转换为相对路径，避免 iframe 内浏览器直连后端端口
  const gatewayBase = typeof process !== "undefined"
    ? (process.env.NEXT_PUBLIC_GATEWAY_BASE_URL as string | undefined)
    : undefined;
  const sanitizedValue = useMemo(() => {
    if (!gatewayBase) return value;
    const base = gatewayBase.replace(/^https?:\/\//, "");
    const escaped = base.replace(/[.*+?^${}()|[\]\\]/g, "\\$&");
    const regex = new RegExp(`https?://${escaped}`, "g");
    return value.replace(regex, "");
  }, [value, gatewayBase]);
  const srcDoc = useMemo(
    () => buildDoc(sanitizedValue, resolvedTheme === "dark"),
    [sanitizedValue, resolvedTheme],
  );

  return (
    <iframe
      sandbox=""
      title="HTML 预览"
      srcDoc={srcDoc}
      className={cn(
        "ui-editor-surface h-80 w-full",
        className,
      )}
    />
  );
}
